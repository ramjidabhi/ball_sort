extends Control
## Shop, Theme Selection, Bottle Skin Selection, Power-up Exchange, and Remove Ads screen.

const BOTTLE_SCENE := preload("res://scenes/gameplay/bottle_view.tscn")

@onready var bg_rect: TextureRect = $Background
@onready var safe_margin: MarginContainer = $SafeMargin
@onready var back_btn: Button = $SafeMargin/RootVBox/Header/BackButton
@onready var coins_label: Label = $SafeMargin/RootVBox/Header/CoinsLabel
@onready var items_vbox: VBoxContainer = $SafeMargin/RootVBox/Scroll/ItemsVBox


func _ready() -> void:
	UIThemeHelper.apply_safe_area(safe_margin, 28)
	back_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("home", false)
	)
	EventBus.coins_changed.connect(func(_b, _d): _rebuild())
	EventBus.theme_changed.connect(func(_t): _rebuild())
	EventBus.bottle_skin_changed.connect(func(_s): _rebuild())
	_rebuild()


func _rebuild() -> void:
	var t := UIThemeHelper.get_active_theme()
	UIThemeHelper.apply_theme_background(bg_rect, t)
	UIThemeHelper.style_button(back_btn, t["card_bg"], Color.WHITE, 14, 24)
	coins_label.text = "%d Coins" % EconomyManager.get_coins()

	for c in items_vbox.get_children():
		c.queue_free()

	_add_section_title("Power-Ups & Rewards")
	_add_action_row(
		"Buy 1 Hint (%d owned)" % EconomyManager.get_hints(),
		"%d Coins" % int(GameConfig.ECONOMY["hint_cost"]),
		Color("#2E86FF"),
		func():
			if EconomyManager.spend_coins(int(GameConfig.ECONOMY["hint_cost"])):
				EconomyManager.add_hints(1)
				AudioManager.play_sfx("reward")
				EventBus.toast_requested.emit("Purchased +1 Hint!")
			else:
				EventBus.toast_requested.emit("Not enough coins!")
	)
	_add_action_row(
		"Buy 1 Extra Bottle (%d owned)" % EconomyManager.get_extra_bottles(),
		"%d Coins" % int(GameConfig.ECONOMY["extra_bottle_cost"]),
		Color("#9B51E0"),
		func():
			if EconomyManager.spend_coins(int(GameConfig.ECONOMY["extra_bottle_cost"])):
				EconomyManager.add_extra_bottles(1)
				AudioManager.play_sfx("reward")
				EventBus.toast_requested.emit("Purchased +1 Extra Bottle!")
			else:
				EventBus.toast_requested.emit("Not enough coins!")
	)
	_add_action_row(
		"Watch Ad for +%d Coins" % int(GameConfig.ECONOMY["rewarded_ad_coins"]),
		"Watch Ad",
		Color("#1ED778"),
		func():
			AdManager.show_rewarded_ad("free_coins")
	)

	_add_section_title("Background Themes")
	var selected_theme := str(SaveManager.data.get("selected_theme", "midnight_aurora"))
	for theme_id in GameConfig.THEMES.keys():
		var info: Dictionary = GameConfig.THEMES[theme_id]
		var unlocked := EconomyManager.is_theme_unlocked(theme_id)
		var is_selected: bool = (str(theme_id) == selected_theme)
		var btn_text := "Selected" if is_selected else ("Select" if unlocked else "%d Coins" % int(info["cost"]))
		var btn_col := Color("#1ED778") if is_selected else (Color("#2E86FF") if unlocked else Color("#FFB82E"))
		var tid := str(theme_id)
		var swatch := _make_theme_swatch(info)
		_add_action_row(info["name"], btn_text, btn_col, func():
			if EconomyManager.unlock_or_select_theme(tid):
				AudioManager.play_sfx("reward" if not unlocked else "click")
			else:
				EventBus.toast_requested.emit("Need %d Coins!" % int(info["cost"]))
		, swatch)

	_add_section_title("Bottle Skins")
	var selected_skin := str(SaveManager.data.get("selected_skin", "classic_vial"))
	for skin_id in GameConfig.BOTTLE_SKINS.keys():
		var info: Dictionary = GameConfig.BOTTLE_SKINS[skin_id]
		var unlocked := EconomyManager.is_skin_unlocked(skin_id)
		var is_selected: bool = (str(skin_id) == selected_skin)
		var btn_text := "Selected" if is_selected else ("Select" if unlocked else "%d Coins" % int(info["cost"]))
		var btn_col := Color("#1ED778") if is_selected else (Color("#2E86FF") if unlocked else Color("#FFB82E"))
		var sid := str(skin_id)
		var preview := _make_skin_preview(str(info["shape"]))
		_add_action_row(info["name"], btn_text, btn_col, func():
			if EconomyManager.unlock_or_select_skin(sid):
				AudioManager.play_sfx("reward" if not unlocked else "click")
			else:
				EventBus.toast_requested.emit("Need %d Coins!" % int(info["cost"]))
		, preview)

	_add_section_title("Ad-Free Experience")
	_add_action_row(
		"Remove Banner & Interstitial Ads",
		"Active" if EconomyManager.has_removed_ads() else "Learn More",
		Color("#FFB82E"),
		func():
			EventBus.popup_requested.emit("remove_ads", {})
	)


func _add_section_title(text: String) -> void:
	var lbl := Label.new()
	lbl.text = text
	lbl.add_theme_font_size_override("font_size", 28)
	lbl.add_theme_color_override("font_color", Color("#5CE1E6"))
	items_vbox.add_child(lbl)


func _add_action_row(title: String, button_text: String, btn_color: Color, callback: Callable, preview_ctrl: Control = null) -> void:
	var t := UIThemeHelper.get_active_theme()
	var panel := PanelContainer.new()
	panel.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(t["card_bg"], 16, Color(1, 1, 1, 0.1), 1))
	var hb := HBoxContainer.new()
	hb.add_theme_constant_override("separation", 16)
	if preview_ctrl != null:
		hb.add_child(preview_ctrl)
	var lbl := Label.new()
	lbl.text = title
	lbl.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	lbl.add_theme_font_size_override("font_size", 24)
	var btn := Button.new()
	btn.custom_minimum_size = Vector2(200, 58)
	btn.text = button_text
	UIThemeHelper.style_button(btn, btn_color, Color("#071222"), 14, 22)
	btn.pressed.connect(callback)
	hb.add_child(lbl)
	hb.add_child(btn)
	panel.add_child(hb)
	items_vbox.add_child(panel)


func _make_theme_swatch(info: Dictionary) -> Control:
	var frame := PanelContainer.new()
	frame.custom_minimum_size = Vector2(64, 64)
	frame.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(info["top_color"], 12, info["accent"], 2))
	var tex_rect := TextureRect.new()
	tex_rect.custom_minimum_size = Vector2(48, 48)
	tex_rect.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
	tex_rect.stretch_mode = TextureRect.STRETCH_SCALE
	UIThemeHelper.apply_theme_background(tex_rect, info)
	frame.add_child(tex_rect)
	return frame


func _make_skin_preview(shape_name: String) -> Control:
	var holder := Control.new()
	holder.custom_minimum_size = Vector2(56, 86)
	var bv: BottleView = BOTTLE_SCENE.instantiate()
	bv.preview_mode = true
	bv.skin_shape = shape_name
	bv.mouse_filter = Control.MOUSE_FILTER_IGNORE
	bv.scale = Vector2(0.32, 0.32)
	bv.position = Vector2(8, 0)
	holder.add_child(bv)
	bv.set_bottle_data(0, BottleData.new(4, PackedInt32Array([0, 1, 5])))
	return holder
