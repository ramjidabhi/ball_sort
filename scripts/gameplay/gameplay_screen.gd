extends Control
## Main Water Sort gameplay controller. Pure PuzzleState is always the single source of truth.

const BOTTLE_SCENE := preload("res://scenes/gameplay/bottle_view.tscn")

@onready var bg_rect: TextureRect = $Background
@onready var safe_margin: MarginContainer = $SafeMargin
@onready var pause_btn: Button = $SafeMargin/RootVBox/TopBar/PauseButton
@onready var level_label: Label = $SafeMargin/RootVBox/TopBar/LevelInfoVBox/LevelLabel
@onready var tier_label: Label = $SafeMargin/RootVBox/TopBar/LevelInfoVBox/TierLabel
@onready var moves_label: Label = $SafeMargin/RootVBox/TopBar/MovesLabel
@onready var coins_label: Label = $SafeMargin/RootVBox/TopBar/CoinsLabel
@onready var mute_btn: Button = $SafeMargin/RootVBox/TopBar/MuteButton
@onready var tutorial_banner: PanelContainer = $SafeMargin/RootVBox/TutorialBanner
@onready var tutorial_label: Label = $SafeMargin/RootVBox/TutorialBanner/TutorialLabel
@onready var board_area: Control = $SafeMargin/RootVBox/BoardArea
@onready var pour_stream: Line2D = $PourStream
@onready var win_particles: CPUParticles2D = $WinParticles
@onready var undo_btn: Button = $SafeMargin/RootVBox/BottomBar/UndoButton
@onready var restart_btn: Button = $SafeMargin/RootVBox/BottomBar/RestartButton
@onready var hint_btn: Button = $SafeMargin/RootVBox/BottomBar/HintButton
@onready var extra_btn: Button = $SafeMargin/RootVBox/BottomBar/ExtraBottleButton

@onready var pause_overlay: ColorRect = $PauseOverlay
@onready var pause_resume_btn: Button = $PauseOverlay/Center/Card/VBox/ResumeButton
@onready var pause_restart_btn: Button = $PauseOverlay/Center/Card/VBox/RestartButton
@onready var pause_settings_btn: Button = $PauseOverlay/Center/Card/VBox/SettingsButton
@onready var pause_home_btn: Button = $PauseOverlay/Center/Card/VBox/HomeButton

@onready var win_overlay: ColorRect = $WinOverlay
@onready var win_stars_label: Label = $WinOverlay/Center/Card/VBox/StarsLabel
@onready var win_stats_label: Label = $WinOverlay/Center/Card/VBox/StatsLabel
@onready var win_reward_label: Label = $WinOverlay/Center/Card/VBox/RewardLabel
@onready var win_next_btn: Button = $WinOverlay/Center/Card/VBox/NextButton
@onready var win_replay_btn: Button = $WinOverlay/Center/Card/VBox/ReplayButton
@onready var win_home_btn: Button = $WinOverlay/Center/Card/VBox/HomeButton

var _level_id: int = 1
var _level_data: Dictionary = {}
var _state: PuzzleState
var _undo_manager: UndoManager = UndoManager.new()
var _bottle_pool: Array[BottleView] = []
var _active_bottles: Array[BottleView] = []
var _selected_idx: int = -1
var _is_pouring: bool = false
var _is_paused: bool = false
var _is_completed: bool = false
var _pour_combo: int = 0


func _ready() -> void:
	UIThemeHelper.apply_safe_area(safe_margin, 24)
	_apply_theme()
	_wire_ui()
	EventBus.popup_requested.connect(_on_popup_requested)
	EventBus.coins_changed.connect(func(_b, _d): _update_hud())
	EventBus.hints_changed.connect(func(_c): _update_hud())
	EventBus.extra_bottles_changed.connect(func(_c): _update_hud())
	board_area.resized.connect(_layout_bottles)

	AdManager.set_banner_visible(not EconomyManager.has_removed_ads())
	_load_level(SceneManager.selected_level_id)


func _apply_theme() -> void:
	var t := UIThemeHelper.get_active_theme()
	UIThemeHelper.apply_theme_background(bg_rect, t)
	UIThemeHelper.style_button(pause_btn, t["card_bg"], Color.WHITE, 14, 24)
	UIThemeHelper.style_button(mute_btn, t["card_bg"], Color.WHITE, 14, 20)
	tutorial_banner.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(Color(0.1, 0.16, 0.34, 0.88), 16, t["accent"], 1))
	UIThemeHelper.style_button(undo_btn, t["card_bg"], Color.WHITE, 16, 22)
	UIThemeHelper.style_button(restart_btn, t["card_bg"], Color.WHITE, 16, 22)
	UIThemeHelper.style_button(hint_btn, Color("#2E86FF"), Color.WHITE, 16, 22)
	UIThemeHelper.style_button(extra_btn, Color("#9B51E0"), Color.WHITE, 16, 22)

	$PauseOverlay/Center/Card.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(t["card_bg"], 24, t["accent"], 2))
	$WinOverlay/Center/Card.add_theme_stylebox_override("panel", UIThemeHelper.make_panel_style(t["card_bg"], 24, Color("#1ED778"), 2))
	UIThemeHelper.style_button(pause_resume_btn, t["accent"], Color("#071222"), 16, 26)
	UIThemeHelper.style_button(pause_restart_btn, Color("#2E86FF"), Color.WHITE, 16, 24)
	UIThemeHelper.style_button(pause_settings_btn, Color("#283254"), Color.WHITE, 16, 24)
	UIThemeHelper.style_button(pause_home_btn, Color("#283254"), Color.WHITE, 16, 24)

	UIThemeHelper.style_button(win_next_btn, Color("#1ED778"), Color("#071222"), 18, 28)
	UIThemeHelper.style_button(win_replay_btn, Color("#2E86FF"), Color.WHITE, 16, 24)
	UIThemeHelper.style_button(win_home_btn, Color("#283254"), Color.WHITE, 16, 24)


func _wire_ui() -> void:
	pause_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		_set_paused(true)
	)
	mute_btn.pressed.connect(func():
		var now_muted := not bool(SaveManager.get_setting("muted", false))
		SaveManager.set_setting("muted", now_muted)
		_update_hud()
		if not now_muted:
			AudioManager.play_sfx("click")
	)
	undo_btn.pressed.connect(_on_undo_pressed)
	restart_btn.pressed.connect(_on_restart_pressed)
	hint_btn.pressed.connect(_on_hint_pressed)
	extra_btn.pressed.connect(_on_extra_bottle_pressed)

	pause_resume_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		_set_paused(false)
	)
	pause_restart_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		_set_paused(false)
		_on_restart_pressed()
	)
	pause_settings_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("settings")
	)
	pause_home_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		if not _is_completed:
			EventBus.level_abandoned.emit(_level_id, _state.move_count if _state != null else 0)
		SceneManager.go_to("home", false)
	)

	win_next_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		win_overlay.visible = false
		var next_id := mini(GameConfig.TOTAL_LEVELS, _level_id + 1)
		SceneManager.selected_level_id = next_id
		_load_level(next_id)
	)
	win_replay_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		win_overlay.visible = false
		_on_restart_pressed()
	)
	win_home_btn.pressed.connect(func():
		AudioManager.play_sfx("click")
		SceneManager.go_to("home", false)
	)


func _load_level(level_id: int) -> void:
	_level_id = level_id
	_level_data = LevelManager.get_level(level_id)
	if _level_data.is_empty():
		EventBus.toast_requested.emit("Level %d unavailable." % level_id)
		SceneManager.go_to("home", false)
		return

	_is_completed = false
	_is_pouring = false
	_is_paused = false
	_selected_idx = -1
	pause_overlay.visible = false
	win_overlay.visible = false
	pour_stream.visible = false

	# Check if we have a saved mid-level state to recover
	var active_save := SaveManager.get_active_puzzle()
	if not active_save.is_empty() and int(active_save.get("level_id", -1)) == level_id:
		_state = PuzzleState.deserialize(active_save["state"])
		_undo_manager.deserialize(active_save.get("undo_history", []))
	else:
		_state = PuzzleState.from_config(_level_data["config"], int(_level_data.get("capacity", 4)))
		_undo_manager.clear()

	var hint_text := str(_level_data.get("tutorial_hint", ""))
	tutorial_banner.visible = not hint_text.is_empty()
	tutorial_label.text = hint_text

	_sync_bottle_nodes()
	_update_hud()
	EventBus.level_started.emit(_level_id)


func _sync_bottle_nodes() -> void:
	for b in _active_bottles:
		b.visible = false
		b.set_selected(false)
		b.set_hint_highlighted(false)
	_active_bottles.clear()

	var needed := _state.bottles.size()
	while _bottle_pool.size() < needed:
		var inst: BottleView = BOTTLE_SCENE.instantiate()
		inst.bottle_tapped.connect(_on_bottle_tapped)
		board_area.add_child(inst)
		_bottle_pool.append(inst)

	for i in range(needed):
		var bv := _bottle_pool[i]
		bv.visible = true
		bv.set_bottle_data(i, _state.bottles[i])
		_active_bottles.append(bv)

	_layout_bottles()


func _layout_bottles() -> void:
	if _active_bottles.is_empty():
		return
	var area_size := board_area.size
	if area_size.x <= 10.0 or area_size.y <= 10.0:
		return

	var count := _active_bottles.size()
	var rows := 1
	if count > 5 and count <= 10:
		rows = 2
	elif count > 10:
		rows = 3

	var max_per_row := int(ceil(float(count) / float(rows)))
	var h_gap := 24.0
	var v_gap := 34.0
	var scale_factor := 1.0
	if max_per_row >= 6 or rows >= 3:
		scale_factor = 0.84
	elif max_per_row == 5:
		scale_factor = 0.92

	var bw := BottleView.BASE_WIDTH * scale_factor
	var bh := BottleView.BASE_HEIGHT * scale_factor
	var total_h := float(rows) * bh + float(rows - 1) * v_gap
	var start_y := maxf(20.0, (area_size.y - total_h) * 0.5)

	var idx := 0
	for r in range(rows):
		var remaining := count - idx
		var cols_in_row := mini(max_per_row, remaining)
		var row_w := float(cols_in_row) * bw + float(cols_in_row - 1) * h_gap
		var start_x := (area_size.x - row_w) * 0.5
		var y := start_y + float(r) * (bh + v_gap)

		for c in range(cols_in_row):
			var bv := _active_bottles[idx]
			bv.set_layout_scale(scale_factor)
			var x := start_x + float(c) * (bw + h_gap)
			bv.set_base_position(Vector2(x, y))
			idx += 1


func _on_bottle_tapped(idx: int) -> void:
	if _is_pouring or _is_paused or _is_completed:
		return

	_clear_hint_highlights()

	if _selected_idx == -1:
		if _state.bottles[idx].is_empty():
			AudioManager.play_sfx("invalid")
			_active_bottles[idx].play_invalid_shake()
			return
		_selected_idx = idx
		_active_bottles[idx].set_selected(true)
		AudioManager.play_sfx("select")
		return

	if _selected_idx == idx:
		_active_bottles[idx].set_selected(false)
		_selected_idx = -1
		AudioManager.play_sfx("click")
		return

	var from_idx := _selected_idx
	var to_idx := idx
	_active_bottles[from_idx].set_selected(false)
	_selected_idx = -1

	var check := MoveValidator.can_pour(_state, from_idx, to_idx)
	if not check["valid"]:
		_pour_combo = 0
		AudioManager.play_sfx("invalid")
		AudioManager.trigger_haptic(30)
		_active_bottles[from_idx].play_invalid_shake()
		EventBus.invalid_move_attempted.emit(from_idx, to_idx)
		return

	await _execute_animated_pour(from_idx, to_idx)


func _execute_animated_pour(from_idx: int, to_idx: int) -> void:
	_is_pouring = true
	EventBus.pouring_started.emit()

	var was_dst_completed := _state.bottles[to_idx].is_completed()
	var res := MoveExecutor.execute_move(_state, from_idx, to_idx)
	if not res["success"]:
		_is_pouring = false
		EventBus.pouring_finished.emit()
		return

	var amount: int = res["amount"]
	_undo_manager.record_move(res["from_idx"], res["to_idx"], res["color_id"], amount)
	SaveManager.data["total_moves"] = int(SaveManager.data.get("total_moves", 0)) + 1
	SaveManager.save_active_puzzle(_level_id, _state, _undo_manager.serialize())

	var pitch := 1.0 + float(mini(4, _pour_combo)) * 0.04
	_pour_combo += 1
	AudioManager.play_sfx("pour", pitch)
	AudioManager.trigger_haptic(18)

	var reduced := bool(SaveManager.get_setting("reduced_animation", false))
	var src_bv := _active_bottles[from_idx]
	var dst_bv := _active_bottles[to_idx]
	if not reduced:
		var dir_sign := 1.0 if dst_bv.global_position.x >= src_bv.global_position.x else -1.0
		var tilt_tween := create_tween().set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_QUAD)
		tilt_tween.tween_property(src_bv, "rotation_degrees", dir_sign * 26.0, 0.1)
		await tilt_tween.finished

		# Prepare destination layers at 0% and source top layers at 100% for smooth drain/fill
		dst_bv.set_bottle_data(to_idx, _state.bottles[to_idx])
		dst_bv.set_pour_fill_state(amount, 0.0)
		src_bv.set_pour_fill_state(amount, 1.0)

		pour_stream.default_color = GameConfig.get_liquid_color(res["color_id"])
		var p0 := src_bv.get_rim_global_position()
		var p2 := dst_bv.get_rim_global_position() + Vector2(0, 14)
		var p1 := (p0 + p2) * 0.5 + Vector2(0, -48.0)
		var arc := PackedVector2Array()
		for k in range(11):
			var u := float(k) / 10.0
			var inv := 1.0 - u
			arc.append(inv * inv * p0 + 2.0 * inv * u * p1 + u * u * p2)
		pour_stream.points = arc
		pour_stream.visible = true

		var flow_tween := create_tween()
		flow_tween.tween_method(func(t: float):
			src_bv.set_pour_fill_state(amount, 1.0 - t)
			dst_bv.set_pour_fill_state(amount, t)
		, 0.0, 1.0, 0.22)
		await flow_tween.finished
		pour_stream.visible = false

		var untilt_tween := create_tween().set_ease(Tween.EASE_IN_OUT).set_trans(Tween.TRANS_QUAD)
		untilt_tween.tween_property(src_bv, "rotation_degrees", 0.0, 0.1)
		await untilt_tween.finished

	src_bv.set_bottle_data(from_idx, _state.bottles[from_idx])
	dst_bv.set_bottle_data(to_idx, _state.bottles[to_idx])
	_update_hud()

	if not was_dst_completed and _state.bottles[to_idx].is_completed() and not _state.is_won():
		AudioManager.play_sfx("reward", 1.25)
		dst_bv.play_complete_pop()

	_is_pouring = false
	EventBus.pouring_finished.emit()
	EventBus.move_executed.emit(from_idx, to_idx, res["color_id"], res["amount"])

	if _state.is_won():
		_handle_level_won()
	elif MoveValidator.is_deadlocked(_state):
		EventBus.toast_requested.emit("No moves left! Try Undo, Extra Bottle, or Restart.")


func _handle_level_won() -> void:
	_is_completed = true
	AudioManager.play_sfx("victory")
	AudioManager.trigger_haptic(45)

	var target := int(_level_data.get("move_target", 20))
	var stars := 3 if _state.move_count <= target else (2 if _state.move_count <= target + 6 else 1)
	var reward := EconomyManager.calculate_level_reward(_level_id, stars)

	SaveManager.record_level_completion(_level_id, _state.move_count, stars)
	EconomyManager.add_coins(reward, "level_complete")
	EventBus.level_completed.emit(_level_id, _state.move_count, stars, reward)

	if not bool(SaveManager.get_setting("low_end_graphics", false)) and not bool(SaveManager.get_setting("reduced_animation", false)):
		win_particles.emitting = true

	win_stars_label.text = "★".repeat(stars) + "☆".repeat(3 - stars)
	win_stats_label.text = "Level %d Complete! Moves: %d (Target: %d)" % [_level_id, _state.move_count, target]
	win_reward_label.text = "+%d Coins Earned!" % reward
	win_overlay.visible = true

	AdManager.maybe_show_interstitial_on_level_complete()


func _on_undo_pressed() -> void:
	if _is_pouring or _is_paused or _is_completed:
		return
	if not _undo_manager.can_undo():
		AudioManager.play_sfx("invalid")
		return
	var ures := _undo_manager.undo(_state)
	if ures["success"]:
		AudioManager.play_sfx("click")
		SaveManager.data["total_undos_used"] = int(SaveManager.data.get("total_undos_used", 0)) + 1
		SaveManager.save_active_puzzle(_level_id, _state, _undo_manager.serialize())
		_sync_bottle_nodes()
		_update_hud()
		EventBus.move_undone.emit()


func _on_restart_pressed() -> void:
	if _is_pouring:
		return
	AudioManager.play_sfx("click")
	SaveManager.clear_active_puzzle()
	_undo_manager.clear()
	_state = PuzzleState.from_config(_level_data["config"], int(_level_data.get("capacity", 4)))
	_selected_idx = -1
	_is_completed = false
	_sync_bottle_nodes()
	_update_hud()
	EventBus.level_restarted.emit(_level_id)


func _on_hint_pressed() -> void:
	if _is_pouring or _is_paused or _is_completed:
		return
	var hint := HintEngine.get_hint(_state)
	if not hint["found"]:
		AudioManager.play_sfx("invalid")
		EventBus.toast_requested.emit("No hint available from this state. Try Undo or Extra Bottle.")
		return
	if not EconomyManager.consume_hint():
		AudioManager.play_sfx("invalid")
		EventBus.toast_requested.emit("Not enough Hints or Coins!")
		return

	AudioManager.play_sfx("reward")
	SaveManager.data["total_hints_used"] = int(SaveManager.data.get("total_hints_used", 0)) + 1
	SaveManager.save_game()
	_clear_hint_highlights()
	_active_bottles[hint["from_idx"]].set_hint_highlighted(true)
	_active_bottles[hint["to_idx"]].set_hint_highlighted(true)
	_update_hud()
	EventBus.hint_provided.emit(hint["from_idx"], hint["to_idx"])


func _on_extra_bottle_pressed() -> void:
	if _is_pouring or _is_paused or _is_completed:
		return
	if _state.extra_bottles_added >= 2:
		AudioManager.play_sfx("invalid")
		EventBus.toast_requested.emit("Maximum 2 extra bottles per level.")
		return
	if not EconomyManager.consume_extra_bottle():
		AudioManager.play_sfx("invalid")
		EventBus.toast_requested.emit("Not enough Extra Bottles or Coins!")
		return

	AudioManager.play_sfx("reward")
	_state.add_empty_bottle()
	SaveManager.data["total_extra_bottles_used"] = int(SaveManager.data.get("total_extra_bottles_used", 0)) + 1
	SaveManager.save_active_puzzle(_level_id, _state, _undo_manager.serialize())
	_sync_bottle_nodes()
	_update_hud()
	EventBus.extra_bottle_added.emit()


func _clear_hint_highlights() -> void:
	for bv in _active_bottles:
		bv.set_hint_highlighted(false)


func _set_paused(paused: bool) -> void:
	_is_paused = paused
	pause_overlay.visible = paused


func _on_popup_requested(popup_name: String, _payload: Dictionary) -> void:
	if popup_name == "pause":
		_set_paused(not _is_paused)


func _update_hud() -> void:
	var tier := GameConfig.get_tier_for_level(_level_id)
	level_label.text = "Level %d" % _level_id
	tier_label.text = tier["label"]
	var target := int(_level_data.get("move_target", 20))
	var moves := _state.move_count if _state != null else 0
	moves_label.text = "Moves: %d / %d" % [moves, target]
	coins_label.text = "%d Coins" % EconomyManager.get_coins()
	undo_btn.disabled = not _undo_manager.can_undo()
	var hints_owned := EconomyManager.get_hints()
	hint_btn.text = ("Hint (%d)" % hints_owned) if hints_owned > 0 else ("Hint (%dc)" % int(GameConfig.ECONOMY["hint_cost"]))
	var extra_owned := EconomyManager.get_extra_bottles()
	extra_btn.text = ("+Bottle (%d)" % extra_owned) if extra_owned > 0 else ("+Bottle (%dc)" % int(GameConfig.ECONOMY["extra_bottle_cost"]))
	mute_btn.text = "Muted" if bool(SaveManager.get_setting("muted", false)) else "Sound"
