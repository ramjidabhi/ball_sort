extends CanvasLayer
## Reusable modal popup host for Daily Rewards, Statistics, No Internet, Remove Ads, Privacy Info, and Toasts.

@onready var dimmer: ColorRect = $Dimmer
@onready var card: PanelContainer = $Dimmer/CenterContainer/Card
@onready var title_label: Label = $Dimmer/CenterContainer/Card/VBox/Header/TitleLabel
@onready var close_btn: Button = $Dimmer/CenterContainer/Card/VBox/Header/CloseButton
@onready var body_vbox: VBoxContainer = $Dimmer/CenterContainer/Card/VBox/BodyVBox
@onready var toast_label: Label = $ToastLabel


func _ready() -> void:
	layer = 50
	dimmer.visible = false
	toast_label.visible = false
	var toast_sb := UIThemeHelper.make_panel_style(Color(0.06, 0.09, 0.2, 0.94), 22, Color(0.36, 0.88, 0.9, 0.6), 2)
	toast_label.add_theme_stylebox_override("normal", toast_sb)
	close_btn.pressed.connect(hide_popup)
	EventBus.popup_requested.connect(_on_popup_requested)
	EventBus.toast_requested.connect(show_toast)


func _on_popup_requested(popup_name: String, payload: Dictionary) -> void:
	match popup_name:
		"daily_rewards":
			show_daily_rewards()
		"statistics":
			show_statistics()
		"no_internet":
			show_no_internet(str(payload.get("reason", "")))
		"remove_ads":
			show_remove_ads()
		"privacy":
			show_privacy_info()


func hide_popup() -> void:
	AudioManager.play_sfx("click")
	dimmer.visible = false
	_clear_body()


func show_toast(message: String) -> void:
	toast_label.text = message
	toast_label.visible = true
	toast_label.modulate.a = 1.0
	var tween := create_tween()
	tween.tween_interval(1.6)
	tween.tween_property(toast_label, "modulate:a", 0.0, 0.35)
	tween.tween_callback(func(): toast_label.visible = false)


func _open_card(title_text: String) -> void:
	_clear_body()
	var theme_data := UIThemeHelper.get_active_theme()
	card.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(theme_data["card_bg"], 26, theme_data["accent"], 2))
	UIThemeHelper.style_button(close_btn, Color(0.28, 0.32, 0.48), Color.WHITE, 14, 24)
	title_label.text = title_text
	dimmer.visible = true


func _clear_body() -> void:
	for child in body_vbox.get_children():
		child.queue_free()


func show_daily_rewards() -> void:
	_open_card("Daily Rewards")
	var current_day := EconomyManager.get_daily_reward_day()
	var can_claim := EconomyManager.can_claim_daily_reward()
	var rewards: Array = GameConfig.ECONOMY["daily_rewards"]

	var grid := GridContainer.new()
	grid.columns = 4
	grid.add_theme_constant_override("h_separation", 12)
	grid.add_theme_constant_override("v_separation", 12)
	body_vbox.add_child(grid)

	for i in range(rewards.size()):
		var day_panel := PanelContainer.new()
		day_panel.custom_minimum_size = Vector2(140, 110)
		var is_today := (i == current_day)
		var bg := Color(0.2, 0.5, 0.45) if (is_today and can_claim) else Color(0.14, 0.18, 0.32)
		day_panel.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(bg, 16, Color(1, 1, 1, 0.2), 1))
		var vb := VBoxContainer.new()
		vb.alignment = BoxContainer.ALIGNMENT_CENTER
		var d_lbl := Label.new()
		d_lbl.text = "Day %d" % (i + 1)
		d_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		d_lbl.add_theme_font_size_override("font_size", 20)
		var r_lbl := Label.new()
		r_lbl.text = "+%d Coins" % int(rewards[i])
		r_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		r_lbl.add_theme_font_size_override("font_size", 20)
		r_lbl.add_theme_color_override("font_color", Color("#FFD984"))
		vb.add_child(d_lbl)
		vb.add_child(r_lbl)
		day_panel.add_child(vb)
		grid.add_child(day_panel)

	var claim_btn := Button.new()
	claim_btn.custom_minimum_size = Vector2(0, 74)
	claim_btn.text = "Claim Today's Reward" if can_claim else "Already Claimed Today"
	claim_btn.disabled = not can_claim
	UIThemeHelper.style_button(claim_btn, Color("#1ED778"), Color("#08141E"), 18, 26)
	claim_btn.pressed.connect(func():
		var amt := EconomyManager.claim_daily_reward()
		if amt > 0:
			AudioManager.play_sfx("reward")
			show_toast("Claimed +%d Coins!" % amt)
			hide_popup()
	)
	body_vbox.add_child(claim_btn)


func show_statistics() -> void:
	_open_card("Player Statistics")
	var d := SaveManager.data
	var stats := [
		["Levels Completed", "%d / %d" % [SaveManager.get_completed_count(), GameConfig.TOTAL_LEVELS]],
		["Highest Unlocked", "Level %d" % int(d.get("highest_unlocked_level", 1))],
		["Current Win Streak", str(int(d.get("win_streak", 0)))],
		["Best Win Streak", str(int(d.get("best_streak", 0)))],
		["Total Moves Made", str(int(d.get("total_moves", 0)))],
		["Total Hints Used", str(int(d.get("total_hints_used", 0)))],
		["Total Undos Used", str(int(d.get("total_undos_used", 0)))],
		["Extra Bottles Used", str(int(d.get("total_extra_bottles_used", 0)))],
	]
	for row in stats:
		var hb := HBoxContainer.new()
		var k := Label.new()
		k.text = row[0]
		k.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		k.add_theme_font_size_override("font_size", 24)
		var v := Label.new()
		v.text = row[1]
		v.add_theme_font_size_override("font_size", 24)
		v.add_theme_color_override("font_color", Color("#5CE1E6"))
		hb.add_child(k)
		hb.add_child(v)
		body_vbox.add_child(hb)


func show_no_internet(reason: String = "") -> void:
	_open_card("No Internet / Service Unavailable")
	var lbl := Label.new()
	lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	lbl.add_theme_font_size_override("font_size", 24)
	lbl.text = "Online ad and store services are currently unavailable%s.\n\nAll 1,000 Color Flow levels remain 100%% playable offline!" % ("" if reason.is_empty() else " (" + reason + ")")
	body_vbox.add_child(lbl)

	var ok_btn := Button.new()
	ok_btn.custom_minimum_size = Vector2(0, 68)
	ok_btn.text = "Continue Playing Offline"
	UIThemeHelper.style_button(ok_btn, Color("#2E86FF"), Color.WHITE, 18, 24)
	ok_btn.pressed.connect(hide_popup)
	body_vbox.add_child(ok_btn)


func show_remove_ads() -> void:
	_open_card("Remove Ads")
	var already := EconomyManager.has_removed_ads()
	var lbl := Label.new()
	lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	lbl.add_theme_font_size_override("font_size", 24)
	if already:
		lbl.text = "Remove Ads is active on your account. Enjoy uninterrupted puzzle gameplay!"
	else:
		lbl.text = "Remove all banner and interstitial ads permanently while keeping optional rewarded ads available for bonus coins.\n\nConnect Google Play Billing in release builds to complete this purchase."
	body_vbox.add_child(lbl)

	if not already:
		var buy_btn := Button.new()
		buy_btn.custom_minimum_size = Vector2(0, 70)
		buy_btn.text = "Purchase via Google Play"
		UIThemeHelper.style_button(buy_btn, Color("#FFB82E"), Color("#181204"), 18, 24)
		buy_btn.pressed.connect(func():
			# Never simulate a purchase; inform the user if Play Billing plugin is not attached.
			if Engine.has_singleton("GodotGooglePlayBilling"):
				show_toast("Connecting to Google Play Billing...")
			else:
				show_no_internet("billing_plugin_not_connected")
		)
		body_vbox.add_child(buy_btn)


func show_privacy_info() -> void:
	_open_card("Privacy & Consent")
	var lbl := Label.new()
	lbl.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	lbl.add_theme_font_size_override("font_size", 22)
	lbl.text = "Color Flow saves your puzzle progress locally on your device. You control optional analytics and personalized ad preferences below."
	body_vbox.add_child(lbl)

	var analytics_toggle := CheckButton.new()
	analytics_toggle.text = "Allow Optional Gameplay Analytics"
	analytics_toggle.button_pressed = bool(SaveManager.get_setting("analytics_consent", true))
	analytics_toggle.add_theme_font_size_override("font_size", 22)
	analytics_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("analytics_consent", v)
	)
	body_vbox.add_child(analytics_toggle)

	var ads_toggle := CheckButton.new()
	ads_toggle.text = "Allow Personalized Ads"
	ads_toggle.button_pressed = bool(SaveManager.get_setting("personalized_ads_consent", false))
	ads_toggle.add_theme_font_size_override("font_size", 22)
	ads_toggle.toggled.connect(func(v: bool):
		SaveManager.set_setting("personalized_ads_consent", v)
		EventBus.privacy_consent_changed.emit(v)
	)
	body_vbox.add_child(ads_toggle)

	var save_btn := Button.new()
	save_btn.custom_minimum_size = Vector2(0, 66)
	save_btn.text = "Save Preferences"
	UIThemeHelper.style_button(save_btn, Color("#2E86FF"), Color.WHITE, 18, 24)
	save_btn.pressed.connect(func():
		SaveManager.set_setting("consent_prompted", true)
		hide_popup()
	)
	body_vbox.add_child(save_btn)
