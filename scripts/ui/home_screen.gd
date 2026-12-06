extends Control
## Main Home screen with Continue Game, Level Select, Daily Rewards, Shop, Settings, Statistics, Remove Ads, and Privacy.

@onready var bg_rect: TextureRect = $Background
@onready var safe_margin: MarginContainer = $SafeMargin
@onready var coins_label: Label = $SafeMargin/RootVBox/TopBar/CoinsBadge/CoinsLabel
@onready var streak_label: Label = $SafeMargin/RootVBox/TopBar/StreakLabel
@onready var settings_btn: Button = $SafeMargin/RootVBox/TopBar/SettingsButton
@onready var progress_label: Label = $SafeMargin/RootVBox/HeroVBox/ProgressLabel
@onready var continue_btn: Button = $SafeMargin/RootVBox/ActionsVBox/ContinueButton
@onready var levels_btn: Button = $SafeMargin/RootVBox/ActionsVBox/Row1/LevelsButton
@onready var daily_btn: Button = $SafeMargin/RootVBox/ActionsVBox/Row1/DailyButton
@onready var shop_btn: Button = $SafeMargin/RootVBox/ActionsVBox/Row2/ShopButton
@onready var stats_btn: Button = $SafeMargin/RootVBox/ActionsVBox/Row2/StatsButton
@onready var remove_ads_btn: Button = $SafeMargin/RootVBox/FooterRow/RemoveAdsButton
@onready var privacy_btn: Button = $SafeMargin/RootVBox/FooterRow/PrivacyButton


func _ready() -> void:
	UIThemeHelper.apply_safe_area(safe_margin, 28)
	_apply_theme()
	_refresh_info()
	_wire_buttons()
	EventBus.coins_changed.connect(func(_b, _d): _refresh_info())
	EventBus.theme_changed.connect(func(_t): _apply_theme())
	EventBus.remove_ads_purchased.connect(_refresh_info)
	AdManager.set_banner_visible(false)


func _apply_theme() -> void:
	var t := UIThemeHelper.get_active_theme()
	UIThemeHelper.apply_theme_background(bg_rect, t)
	UIThemeHelper.style_button(continue_btn, t["accent"], Color("#071222"), 22, 34)
	UIThemeHelper.style_button(levels_btn, t["card_bg"], Color.WHITE, 18, 26)
	UIThemeHelper.style_button(daily_btn, t["card_bg"], Color.WHITE, 18, 26)
	UIThemeHelper.style_button(shop_btn, t["card_bg"], Color.WHITE, 18, 26)
	UIThemeHelper.style_button(stats_btn, t["card_bg"], Color.WHITE, 18, 26)
	UIThemeHelper.style_button(settings_btn, t["card_bg"], Color.WHITE, 16, 24)
	UIThemeHelper.style_button(remove_ads_btn, Color("#FFB82E"), Color("#181204"), 16, 22)
	UIThemeHelper.style_button(privacy_btn, t["card_bg"], Color(0.82, 0.88, 1.0), 16, 22)


func _refresh_info() -> void:
	coins_label.text = "%d Coins" % EconomyManager.get_coins()
	var streak := int(SaveManager.data.get("win_streak", 0))
	streak_label.text = "Streak: %d" % streak
	var completed := SaveManager.get_completed_count()
	progress_label.text = "%d / %d Levels Completed" % [completed, GameConfig.TOTAL_LEVELS]

	var active := SaveManager.get_active_puzzle()
	var target_level := int(SaveManager.data.get("current_level", 1))
	if not active.is_empty():
		target_level = int(active.get("level_id", target_level))
		continue_btn.text = "Resume Level %d" % target_level
	else:
		continue_btn.text = "Play Level %d" % target_level

	remove_ads_btn.visible = not EconomyManager.has_removed_ads()
	if EconomyManager.can_claim_daily_reward():
		daily_btn.text = "Daily Reward ●"
	else:
		daily_btn.text = "Daily Rewards"


func _wire_buttons() -> void:
	continue_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		var active := SaveManager.get_active_puzzle()
		var lvl := int(active.get("level_id", SaveManager.data.get("current_level", 1)))
		SceneManager.play_level(lvl)
	)
	levels_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("level_select")
	)
	daily_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		EventBus.popup_requested.emit("daily_rewards", {})
	)
	shop_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("shop")
	)
	stats_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		EventBus.popup_requested.emit("statistics", {})
	)
	settings_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("settings")
	)
	remove_ads_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		EventBus.popup_requested.emit("remove_ads", {})
	)
	privacy_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		EventBus.popup_requested.emit("privacy", {})
	)
