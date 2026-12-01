package dev.aurora.client.atmosphere;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.aurora.Aurora;
import dev.aurora.client.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * The aurora band: one additive ribbon of textured quads in the northern sky.
 *
 * <p>The mesh is a spherical patch around the camera — {@value #SEGMENTS}
 * azimuth columns between {@code -50°} and {@code +50°} of north, two elevation
 * rows around the configured centre. Vertices are baked once into a GPU buffer
 * and redrawn with the vanilla celestial pipeline, which is additive and does
 * not write depth: the band adds light to the night sky and terrain drawn later
 * always covers it. The only per-frame work is one uniform write and one draw
 * call; the strength and the slow pulse travel in the colour modulator, so no
 * vertex is touched again until the elevation or a colour changes.</p>
 *
 * <p>The band is built in the camera's view space, not in the celestial frame:
 * an aurora hangs in the atmosphere and therefore stays put in the world while
 * the stars wheel behind it. Nothing here reads gameplay state, and everything
 * is skipped when the feature is off, the night factor is zero, or the texture
 * is missing — see {@link #render}.</p>
 */
public final class AuroraBand {
	private static final AuroraBand INSTANCE = new AuroraBand();

	private static final ResourceLocation TEXTURE =
		ResourceLocation.fromNamespaceAndPath("aurora", "textures/environment/aurora_band.png");
	/** Azimuth columns in the ribbon. */
	private static final int SEGMENTS = 96;
	/** Distance from the camera; the same shell the stars use. */
	private static final float RADIUS = 100.0F;
	/** Half-width of the band in azimuth, in degrees, centred on north. */
	private static final float HALF_AZIMUTH = 50.0F;
	/** Half-height of the band in elevation, in degrees. */
	private static final float HALF_ELEVATION = 14.0F;
	private static final float DEGREES_TO_RADIANS = (float) (Math.PI / 180.0);
	private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_TEX_COLOR;
	private static final int VERTICES_PER_QUAD = 4;
	private static final int VERTEX_COUNT = SEGMENTS * VERTICES_PER_QUAD;
	private static final int BUFFER_BYTES = VERTEX_COUNT * FORMAT.getVertexSize();
	/** {@code GpuBuffer.USAGE_VERTEX}; vanilla uses the same flag for sky meshes. */
	private static final int VERTEX_BUFFER_USAGE = GpuBuffer.USAGE_VERTEX;
	private static final float PULSE_SPEED = 0.0006F;
	private static final float PULSE_FLOOR = 0.85F;
	private static final long PULSE_WRAP = 24000L;
	private static final float MINIMUM_ALPHA = 0.001F;

	private final Vector4f tint = new Vector4f();
	private final Vector3f modelOffset = new Vector3f();
	private final Matrix4f textureMatrix = new Matrix4f();

	private GpuBuffer mesh;
	private int indexCount;
	private int builtElevation = Integer.MIN_VALUE;
	private int builtLow = -1;
	private int builtHigh = -1;
	private boolean textureChecked;
	private boolean texturePresent;
	private boolean disabled;

	private AuroraBand() {
	}

	public static AuroraBand get() {
		return INSTANCE;
	}

	/**
	 * Draws the band for this frame.
	 *
	 * <p>Everything that can throw lives inside the guard: a device that rejects
	 * the pass, a buffer that cannot be created, a texture that never uploads.
	 * One failure disables the band for the session and the sky keeps rendering
	 * without it.</p>
	 *
	 * @param settings the validated atmosphere group
	 * @param alpha    night factor times configured strength, 0..1
	 * @param gameTime {@code Level#getGameTime()}, drives the slow pulse
	 */
	public void render(AuroraConfig.Atmosphere settings, float alpha, long gameTime) {
		if (disabled || alpha <= MINIMUM_ALPHA) {
			return;
		}

		try {
			draw(settings, alpha, gameTime);
		} catch (RuntimeException exception) {
			disable(exception);
		}
	}

	private void draw(AuroraConfig.Atmosphere settings, float alpha, long gameTime) {
		if (!textureAvailable()) {
			return;
		}

		AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(TEXTURE);
		GpuTextureView view;

		try {
			view = texture.getTextureView();
		} catch (IllegalStateException notUploadedYet) {
			// The texture manager loads on the next resource reload; try again then.
			return;
		}

		ensureMesh(settings);

		if (mesh == null) {
			return;
		}

		float pulse = PULSE_FLOOR + (1.0F - PULSE_FLOOR) * Mth.sin((gameTime % PULSE_WRAP) * PULSE_SPEED);
		tint.set(1.0F, 1.0F, 1.0F, Mth.clamp(alpha * pulse, 0.0F, 1.0F));

		Matrix4fStack modelView = RenderSystem.getModelViewStack();
		GpuBufferSlice transform = RenderSystem.getDynamicUniforms()
			.writeTransform(modelView, tint, modelOffset, textureMatrix, 0.0F);
		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
		GpuBuffer indexBuffer = indices.getBuffer(indexCount);
		Minecraft minecraft = Minecraft.getInstance();
		GpuTextureView color = RenderSystem.outputColorTextureOverride != null
			? RenderSystem.outputColorTextureOverride
			: minecraft.getMainRenderTarget().getColorTextureView();
		GpuTextureView depth = RenderSystem.outputDepthTextureOverride != null
			? RenderSystem.outputDepthTextureOverride
			: minecraft.getMainRenderTarget().getDepthTextureView();

		try (RenderPass pass = RenderSystem.getDevice()
				.createCommandEncoder()
				.createRenderPass(() -> "Aurora band", color, OptionalInt.empty(), depth, OptionalDouble.empty())) {
			pass.setPipeline(RenderPipelines.CELESTIAL);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transform);
			pass.bindSampler("Sampler0", view);
			pass.setVertexBuffer(0, mesh);
			pass.setIndexBuffer(indexBuffer, indices.type());
			pass.drawIndexed(0, 0, indexCount, 1);
		}
	}

	/**
	 * Checks the resource once. A resource pack can override the file but not
	 * remove it, so a single answer is enough; a missing file means the jar is
	 * broken and the band is skipped instead of drawing the missing-texture
	 * checkerboard.
	 */
	private boolean textureAvailable() {
		if (!textureChecked) {
			textureChecked = true;
			texturePresent = Minecraft.getInstance().getResourceManager().getResource(TEXTURE).isPresent();

			if (!texturePresent) {
				Aurora.LOGGER.warn("Missing texture {}; the aurora band is skipped", TEXTURE);
			}
		}

		return texturePresent;
	}

	/** Rebuilds only when a setting that is baked into the vertices changed. */
	private void ensureMesh(AuroraConfig.Atmosphere settings) {
		int elevation = settings.auroraElevation;
		int low = settings.auroraLowColor & 0xFFFFFF;
		int high = settings.auroraHighColor & 0xFFFFFF;

		if (mesh != null && elevation == builtElevation && low == builtLow && high == builtHigh) {
			return;
		}

		rebuild(elevation, low, high);
	}

	private void rebuild(int elevation, int low, int high) {
		closeMesh();
		builtElevation = elevation;
		builtLow = low;
		builtHigh = high;

		float lowElevation = (elevation - HALF_ELEVATION) * DEGREES_TO_RADIANS;
		float highElevation = (elevation + HALF_ELEVATION) * DEGREES_TO_RADIANS;
		int lowColor = 0xFF000000 | low;
		int highColor = 0xFF000000 | high;

		// A rebuild is rare (a setting changed), so the scratch buffer lives for
		// the call only, exactly like the vanilla sky meshes. Holding one as a
		// field would keep a direct buffer alive for a band that never changes.
		try (ByteBufferBuilder scratch = ByteBufferBuilder.exactlySized(BUFFER_BYTES)) {
			BufferBuilder builder = new BufferBuilder(scratch, VertexFormat.Mode.QUADS, FORMAT);

			for (int segment = 0; segment < SEGMENTS; segment++) {
				float u0 = segment / (float) SEGMENTS;
				float u1 = (segment + 1) / (float) SEGMENTS;
				float azimuth0 = (-HALF_AZIMUTH + 2.0F * HALF_AZIMUTH * u0) * DEGREES_TO_RADIANS;
				float azimuth1 = (-HALF_AZIMUTH + 2.0F * HALF_AZIMUTH * u1) * DEGREES_TO_RADIANS;

				// Counter-clockwise as seen from the camera, which is the winding the
				// celestial pipeline keeps when it culls back faces.
				addVertex(builder, azimuth0, lowElevation, u0, 1.0F, lowColor);
				addVertex(builder, azimuth1, lowElevation, u1, 1.0F, lowColor);
				addVertex(builder, azimuth1, highElevation, u1, 0.0F, highColor);
				addVertex(builder, azimuth0, highElevation, u0, 0.0F, highColor);
			}

			try (MeshData data = builder.build()) {
				if (data == null) {
					return;
				}

				mesh = RenderSystem.getDevice().createBuffer(() -> "Aurora band", VERTEX_BUFFER_USAGE, data.vertexBuffer());
				indexCount = data.drawState().indexCount();
			}
		}
	}

	private static void addVertex(BufferBuilder builder, float azimuth, float elevation, float u, float v, int color) {
		float horizontal = Mth.cos(elevation);
		float x = RADIUS * horizontal * Mth.sin(azimuth);
		float y = RADIUS * Mth.sin(elevation);
		// North is -Z, so azimuth 0 puts the centre of the band due north.
		float z = -RADIUS * horizontal * Mth.cos(azimuth);
		builder.addVertex(x, y, z).setUv(u, v).setColor(color);
	}

	private void closeMesh() {
		if (mesh != null) {
			mesh.close();
			mesh = null;
		}

		indexCount = 0;
	}

	private void disable(RuntimeException exception) {
		disabled = true;

		try {
			closeMesh();
		} catch (RuntimeException ignored) {
			// The device is already unhappy; dropping the reference is enough.
			mesh = null;
			indexCount = 0;
		}

		Aurora.LOGGER.warn("Aurora band disabled after a render failure", exception);
	}
}
