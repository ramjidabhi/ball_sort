extends Control
## Settings screen for audio, haptics, accessibility, low-end graphics, and privacy.

@onready var bg_rect: TextureRect = $Background
@onready var safe_margin: MarginContainer = $SafeMargin
@onready var back_btn: Button = $SafeMargin/RootVBox/Header/BackButton
@onready var music_slider: HSlider = $SafeMargin/RootVBox/Scroll/ItemsVBox/MusicRow/MusicSlider
@onready var sfx_slider: HSlider = $SafeMargin/RootVBox/Scroll/ItemsVBox/SfxRow/SfxSlider
@onready var mute_toggle: CheckButton = $SafeMargin/RootVBox/Scroll/ItemsVBox/MuteToggle
@onready var haptics_toggle: CheckButton = $SafeMargin/RootVBox/Scroll/ItemsVBox/HapticsToggle
@onready var colorblind_toggle: CheckButton = $SafeMargin/RootVBox/Scroll/ItemsVBox/ColorblindToggle
@onready var low_end_toggle: CheckButton = $SafeMargin/RootVBox/Scroll/ItemsVBox/LowEndToggle
@onready var reduced_anim_toggle: CheckButton = $SafeMargin/RootVBox/Scroll/ItemsVBox/ReducedAnimToggle
@onready var privacy_btn: Button = $SafeMargin/RootVBox/Scroll/ItemsVBox/PrivacyButton


func _ready() -> void:
	UIThemeHelper.apply_safe_area(safe_margin, 28)
	var t := UIThemeHelper.get_active_theme()
	UIThemeHelper.apply_theme_background(bg_rect, t)
	UIThemeHelper.style_button(back_btn, t["card_bg"], Color.WHITE, 14, 24)
	UIThemeHelper.style_button(privacy_btn, t["card_bg"], Color.WHITE, 16, 24)

	music_slider.value = float(SaveManager.get_setting("music_volume", 0.75)) * 100.0
	sfx_slider.value = float(SaveManager.get_setting("sfx_volume", 0.9)) * 100.0
	mute_toggle.button_pressed = bool(SaveManager.get_setting("muted", false))
	haptics_toggle.button_pressed = bool(SaveManager.get_setting("haptics", true))
	colorblind_toggle.button_pressed = bool(SaveManager.get_setting("colorblind_mode", false))
	low_end_toggle.button_pressed = bool(SaveManager.get_setting("low_end_graphics", false))
	reduced_anim_toggle.button_pressed = bool(SaveManager.get_setting("reduced_animation", false))

	back_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.handle_back_button()
	)
	music_slider.value_changed.connect(func(v: float):
		SaveManager.set_setting("music_volume", v / 100.0)
	)
	sfx_slider.value_changed.connect(func(v: float):
		SaveManager.set_setting("sfx_volume", v / 100.0)
	)
	mute_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("muted", v)
	)
	haptics_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("haptics", v)
		if v:
			AudioManager.trigger_haptic(25)
	)
	colorblind_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("colorblind_mode", v)
		EventBus.colorblind_mode_changed.emit(v)
	)
	low_end_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("low_end_graphics", v)
		EventBus.low_end_graphics_changed.emit(v)
	)
	reduced_anim_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("reduced_animation", v)
		EventBus.reduced_animation_changed.emit(v)
	)
	privacy_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		EventBus.popup_requested.emit("privacy", {})
	)
