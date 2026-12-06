extends Control
## Paginated Level Selection screen grouped by the 7 difficulty tiers across all 1,000 levels.

const LEVELS_PER_PAGE := 50

@onready var bg_rect: TextureRect = $Background
@onready var safe_margin: MarginContainer = $SafeMargin
@onready var back_btn: Button = $SafeMargin/RootVBox/Header/BackButton
@onready var title_label: Label = $SafeMargin/RootVBox/Header/TitleLabel
@onready var current_btn: Button = $SafeMargin/RootVBox/Header/CurrentButton
@onready var tier_tabs: HBoxContainer = $SafeMargin/RootVBox/TierScroll/TierTabs
@onready var level_grid: GridContainer = $SafeMargin/RootVBox/GridScroll/LevelGrid
@onready var prev_page_btn: Button = $SafeMargin/RootVBox/Pagination/PrevPageButton
@onready var page_label: Label = $SafeMargin/RootVBox/Pagination/PageLabel
@onready var next_page_btn: Button = $SafeMargin/RootVBox/Pagination/NextPageButton

var _selected_tier_idx: int = 0
var _page_idx: int = 0


func _ready() -> void:
	UIThemeHelper.apply_safe_area(safe_margin, 24)
	var t := UIThemeHelper.get_active_theme()
	UIThemeHelper.apply_theme_background(bg_rect, t)
	UIThemeHelper.style_button(back_btn, t["card_bg"], Color.WHITE, 14, 24)
	UIThemeHelper.style_button(current_btn, t["accent"], Color("#071222"), 14, 22)
	UIThemeHelper.style_button(prev_page_btn, t["card_bg"], Color.WHITE, 14, 24)
	UIThemeHelper.style_button(next_page_btn, t["card_bg"], Color.WHITE, 14, 24)

	back_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("home", false)
	)
	current_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		_select_tier_for_current_level()
	)
	prev_page_btn.pressed.connect(func():
		if _page_idx > 0:
			AudioManager.play_sfx("click")
			_page_idx -= 1
			_render_grid()
	)
	next_page_btn.pressed.connect(func():
		var tier: Dictionary = GameConfig.DIFFICULTY_TIERS[_selected_tier_idx]
		var total := int(tier["max_level"]) - int(tier["min_level"]) + 1
		var max_page := maxi(0, int(ceil(float(total) / float(LEVELS_PER_PAGE))) - 1)
		if _page_idx < max_page:
			AudioManager.play_sfx("click")
			_page_idx += 1
			_render_grid()
	)

	_build_tier_tabs()
	_select_tier_for_current_level()


func _select_tier_for_current_level() -> void:
	var cur := int(SaveManager.data.get("current_level", 1))
	for i in range(GameConfig.DIFFICULTY_TIERS.size()):
		var tier := GameConfig.DIFFICULTY_TIERS[i]
		if cur >= int(tier["min_level"]) and cur <= int(tier["max_level"]):
			_selected_tier_idx = i
			_page_idx = int(floor(float(cur - int(tier["min_level"])) / float(LEVELS_PER_PAGE)))
			break
	_render_tabs()
	_render_grid()


func _build_tier_tabs() -> void:
	for i in range(GameConfig.DIFFICULTY_TIERS.size()):
		var tier := GameConfig.DIFFICULTY_TIERS[i]
		var btn := Button.new()
		btn.custom_minimum_size = Vector2(160, 56)
		btn.text = "%s\n%d-%d" % [tier["label"], tier["min_level"], tier["max_level"]]
		btn.pressed.connect(func():
			AudioManager.play_sfx("click")
			_selected_tier_idx = i
			_page_idx = 0
			_render_tabs()
			_render_grid()
		)
		tier_tabs.add_child(btn)


func _render_tabs() -> void:
	var t := UIThemeHelper.get_active_theme()
	for i in range(tier_tabs.get_child_count()):
		var btn: Button = tier_tabs.get_child(i)
		var tier := GameConfig.DIFFICULTY_TIERS[i]
		if i == _selected_tier_idx:
			UIThemeHelper.style_button(btn, tier["accent"], Color("#071222"), 14, 18)
		else:
			UIThemeHelper.style_button(btn, t["card_bg"], Color(0.85, 0.9, 1.0), 14, 18)


func _render_grid() -> void:
	for child in level_grid.get_children():
		child.queue_free()

	var tier := GameConfig.DIFFICULTY_TIERS[_selected_tier_idx]
	var min_lvl := int(tier["min_level"])
	var max_lvl := int(tier["max_level"])
	var total := max_lvl - min_lvl + 1
	var max_page := maxi(0, int(ceil(float(total) / float(LEVELS_PER_PAGE))) - 1)
	_page_idx = clampi(_page_idx, 0, max_page)

	var start_lvl := min_lvl + _page_idx * LEVELS_PER_PAGE
	var end_lvl := mini(max_lvl, start_lvl + LEVELS_PER_PAGE - 1)
	var highest_unlocked := int(SaveManager.data.get("highest_unlocked_level", 1))
	var t := UIThemeHelper.get_active_theme()

	title_label.text = "%s (%d–%d)" % [tier["label"], min_lvl, max_lvl]
	page_label.text = "Page %d / %d" % [_page_idx + 1, max_page + 1]
	prev_page_btn.disabled = (_page_idx <= 0)
	next_page_btn.disabled = (_page_idx >= max_page)

	for lvl_id in range(start_lvl, end_lvl + 1):
		var btn := Button.new()
		btn.custom_minimum_size = Vector2(160, 120)
		var unlocked := lvl_id <= highest_unlocked
		var stars := SaveManager.get_level_stars(lvl_id)
		var completed := SaveManager.is_level_completed(lvl_id)

		if not unlocked:
			btn.text = "%d\nLocked" % lvl_id
			btn.disabled = true
			UIThemeHelper.style_button(btn, Color(0.1, 0.12, 0.2), Color(0.5, 0.55, 0.7), 16, 20)
		elif completed:
			var star_str := "★".repeat(stars) + "☆".repeat(3 - stars)
			btn.text = "%d\n%s" % [lvl_id, star_str]
			UIThemeHelper.style_button(btn, Color(0.14, 0.36, 0.34), Color("#FFD984"), 16, 22)
		else:
			btn.text = "%d\nPlay" % lvl_id
			UIThemeHelper.style_button(btn, t["accent"], Color("#071222"), 16, 22)

		if unlocked:
			var id_capture := lvl_id
			btn.pressed.connect(func():
				AudioManager.play_sfx("click")
				SceneManager.play_level(id_capture)
			)
		level_grid.add_child(btn)
