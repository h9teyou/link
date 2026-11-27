package dev.aurora.client.feature;

/**
 * Stable feature ids shared by the registry, the menu and the mixins.
 *
 * <p>Ids are part of the config file, so they must never be renamed without a
 * migration. Keeping them in one place makes that rule visible.</p>
 */
public final class FeatureIds {
	public static final String CUSTOM_CROSSHAIR = "custom_crosshair";
	public static final String HIT_MARKER = "hit_marker";
	public static final String HUD_VISIBILITY = "hud_visibility";
	public static final String ZOOM = "zoom";
	public static final String NO_BOB = "no_bob";
	public static final String HURT_CAM = "hurt_cam";
	public static final String TIME_CHANGER = "time_changer";
	public static final String FULLBRIGHT = "fullbright";
	public static final String FOG = "fog";
	public static final String VIEW_MODEL = "view_model";
	public static final String ASPECT_RATIO = "aspect_ratio";
	public static final String PARTICLES = "particles";
	public static final String STREAMER_MODE = "streamer_mode";
	public static final String REMOVE_FIRE = "remove_fire";
	public static final String REMOVE_WATER = "remove_water";
	public static final String REMOVE_VIGNETTE = "remove_vignette";
	public static final String REMOVE_PUMPKIN = "remove_pumpkin";
	public static final String REMOVE_SCOREBOARD = "remove_scoreboard";
	public static final String WATERMARK = "watermark";
	public static final String EFFECTS_HUD = "effects_hud";
	public static final String ARMOR_HUD = "armor_hud";
	public static final String DEATH_COORDS = "death_coords";

	private FeatureIds() {
	}
}
