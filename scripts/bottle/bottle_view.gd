class_name BottleView
extends Control
## Visual representation of a single Water Sort bottle with original shapes,
## animated liquid layers, accessibility symbols, selection lift, and shake feedback.

signal bottle_tapped(bottle_index: int)

const BASE_WIDTH := 116.0
const BASE_HEIGHT := 270.0
const LIQUID_PADDING_X := 14.0
const LIQUID_BOTTOM_PAD := 16.0
const LIQUID_TOP_PAD := 44.0

var bottle_index: int = 0
var capacity: int = 4
var layers: PackedInt32Array = PackedInt32Array()
var skin_shape: String = "vial"
var is_selected: bool = false
var is_hint_highlighted: bool = false
var is_completed: bool = false
var colorblind_mode: bool = false
var low_end_graphics: bool = false

var _base_position: Vector2 = Vector2.ZERO
var _layout_scale: float = 1.0
var _wave_phase: float = 0.0
var _wave_accum: float = 0.0
var _active_tween: Tween
var _reduced_animation: bool = false
var _animated_top_count: int = 0
var _animated_top_ratio: float = 1.0
var preview_mode: bool = false


func _ready() -> void:
	set_physics_process(false)
	custom_minimum_size = Vector2(BASE_WIDTH, BASE_HEIGHT)
	size = custom_minimum_size
	pivot_offset = Vector2(BASE_WIDTH * 0.5, BASE_HEIGHT * 0.5)
	mouse_filter = Control.MOUSE_FILTER_STOP
	colorblind_mode = bool(SaveManager.get_setting("colorblind_mode", false))
	low_end_graphics = bool(SaveManager.get_setting("low_end_graphics", false))
	_reduced_animation = bool(SaveManager.get_setting("reduced_animation", false))
	if not preview_mode:
		skin_shape = GameConfig.BOTTLE_SKINS.get(
			str(SaveManager.data.get("selected_skin", "classic_vial")),
			GameConfig.BOTTLE_SKINS["classic_vial"]
		)["shape"]
		EventBus.colorblind_mode_changed.connect(func(v): colorblind_mode = v; queue_redraw())
		EventBus.low_end_graphics_changed.connect(func(v): low_end_graphics = v; _update_processing(); queue_redraw())
		EventBus.reduced_animation_changed.connect(func(v): _reduced_animation = v; _update_processing(); queue_redraw())
		EventBus.bottle_skin_changed.connect(_on_skin_changed)
	_update_processing()


func _process(delta: float) -> void:
	_wave_phase += delta * 3.4
	_wave_accum += delta
	if _wave_accum >= 0.042:
		_wave_accum = 0.0
		queue_redraw()


func _update_processing() -> void:
	var should_animate := not low_end_graphics and not _reduced_animation and not layers.is_empty() and not is_completed
	set_process(should_animate)


func _gui_input(event: InputEvent) -> void:
	if event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
		bottle_tapped.emit(bottle_index)
		accept_event()
	elif event is InputEventScreenTouch and event.pressed:
		bottle_tapped.emit(bottle_index)
		accept_event()


## Updates the bottle's data model state and triggers a redraw.
func set_bottle_data(index: int, data: BottleData) -> void:
	bottle_index = index
	capacity = data.capacity
	layers = data.layers.duplicate()
	is_completed = data.is_completed()
	_animated_top_count = 0
	_animated_top_ratio = 1.0
	_update_processing()
	queue_redraw()


func set_layout_scale(s: float) -> void:
	_layout_scale = s
	scale = Vector2(s, s)


## Configures the top `count` layers to render at `ratio` (0.0..1.0) for smooth drain/fill tweening.
func set_pour_fill_state(count: int, ratio: float) -> void:
	_animated_top_count = maxi(0, count)
	_animated_top_ratio = clampf(ratio, 0.0, 1.0)
	queue_redraw()


## Plays a snappy scale pop when a bottle is newly completed.
func play_complete_pop() -> void:
	if _reduced_animation:
		return
	var tw := create_tween().set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_BACK)
	tw.tween_property(self, "scale", Vector2(_layout_scale * 1.1, _layout_scale * 1.1), 0.12)
	tw.tween_property(self, "scale", Vector2(_layout_scale, _layout_scale), 0.14)


func set_base_position(pos: Vector2) -> void:
	_base_position = pos
	position = pos


func set_selected(selected: bool) -> void:
	if is_selected == selected:
		return
	is_selected = selected
	_kill_active_tween()
	var target_y := _base_position.y - (26.0 if selected else 0.0)
	var dur := 0.02 if bool(SaveManager.get_setting("reduced_animation", false)) else 0.14
	_active_tween = create_tween().set_ease(Tween.EASE_OUT).set_trans(Tween.TRANS_BACK)
	_active_tween.tween_property(self, "position:y", target_y, dur)
	queue_redraw()


func set_hint_highlighted(highlighted: bool) -> void:
	is_hint_highlighted = highlighted
	queue_redraw()


## Plays a quick horizontal shake animation for invalid moves.
func play_invalid_shake() -> void:
	_kill_active_tween()
	var base_x := _base_position.x
	if bool(SaveManager.get_setting("reduced_animation", false)):
		return
	_active_tween = create_tween()
	_active_tween.tween_property(self, "position:x", base_x - 10.0, 0.04)
	_active_tween.tween_property(self, "position:x", base_x + 10.0, 0.05)
	_active_tween.tween_property(self, "position:x", base_x - 7.0, 0.04)
	_active_tween.tween_property(self, "position:x", base_x, 0.04)


## Returns the world/global center of the bottle's rim for pouring stream alignment.
func get_rim_global_position() -> Vector2:
	return global_position + Vector2(size.x * 0.5, 18.0)


func _on_skin_changed(skin_id: String) -> void:
	if GameConfig.BOTTLE_SKINS.has(skin_id):
		skin_shape = GameConfig.BOTTLE_SKINS[skin_id]["shape"]
		queue_redraw()


func _kill_active_tween() -> void:
	if _active_tween != null and _active_tween.is_valid():
		_active_tween.kill()


func _draw() -> void:
	var w := size.x
	var h := size.y

	# 1. Soft shadow beneath bottle
	if not low_end_graphics:
		draw_rect(Rect2(16, h - 10, w - 32, 10), Color(0, 0, 0, 0.22), true)

	# 2. Glass interior backdrop
	var glass_bg := Color(1.0, 1.0, 1.0, 0.07)
	var body_rect := Rect2(LIQUID_PADDING_X - 4, LIQUID_TOP_PAD - 8, w - (LIQUID_PADDING_X - 4) * 2.0, h - LIQUID_TOP_PAD - LIQUID_BOTTOM_PAD + 12)
	draw_rect(body_rect, glass_bg, true)

	# 3. Liquid layers (bottom to top)
	var usable_h := h - LIQUID_TOP_PAD - LIQUID_BOTTOM_PAD
	var layer_h := usable_h / float(maxi(1, capacity))
	var liquid_w := w - LIQUID_PADDING_X * 2.0
	var static_count := layers.size() - mini(_animated_top_count, layers.size())

	for i in range(layers.size()):
		var cid := layers[i]
		var base_col := GameConfig.get_liquid_color(cid)
		var hi_col := GameConfig.get_liquid_highlight(cid)
		var y_bottom := h - LIQUID_BOTTOM_PAD - float(i) * layer_h
		var draw_h := layer_h
		if i >= static_count:
			# Collapse/expand the animated top group smoothly from its base
			var group_idx := i - static_count
			var base_group_y := h - LIQUID_BOTTOM_PAD - float(static_count) * layer_h
			draw_h = layer_h * _animated_top_ratio
			y_bottom = base_group_y - float(group_idx) * draw_h
			if draw_h <= 0.5:
				continue
		var y_top := y_bottom - draw_h
		if i == 0 and draw_h >= 10.0:
			# Inset bottom corners slightly so liquid sits cleanly inside curved glass base
			var top_rect := Rect2(LIQUID_PADDING_X, y_top, liquid_w, draw_h - 8.0)
			draw_rect(top_rect, base_col, true)
			var bot_rect := Rect2(LIQUID_PADDING_X + 7.0, y_bottom - 9.0, liquid_w - 14.0, 9.0)
			draw_rect(bot_rect, base_col, true)
			draw_circle(Vector2(LIQUID_PADDING_X + 8.0, y_bottom - 8.0), 8.0, base_col)
			draw_circle(Vector2(LIQUID_PADDING_X + liquid_w - 8.0, y_bottom - 8.0), 8.0, base_col)
		else:
			var rect := Rect2(LIQUID_PADDING_X, y_top, liquid_w, draw_h + 1.0)
			draw_rect(rect, base_col, true)

		# Subtle top meniscus on the uppermost visible layer
		if i == layers.size() - 1:
			var wave_offset := 0.0 if low_end_graphics else sin(_wave_phase + float(bottle_index)) * 2.0
			draw_line(
				Vector2(LIQUID_PADDING_X, y_top + wave_offset),
				Vector2(LIQUID_PADDING_X + liquid_w, y_top - wave_offset),
				hi_col,
				3.0,
				true
			)

		# Specular vertical liquid highlight
		if draw_h > 6.0:
			draw_rect(Rect2(LIQUID_PADDING_X + 6, y_top + 2, 7, draw_h - 4), Color(1, 1, 1, 0.16), true)

		# Accessibility symbol for colorblind mode
		if colorblind_mode and draw_h >= 14.0:
			var sym := GameConfig.get_liquid_symbol(cid)
			var font := ThemeDB.fallback_font
			var text_pos := Vector2(w * 0.5 - 8.0, y_top + draw_h * 0.65)
			draw_string(font, text_pos, sym, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, Color(1, 1, 1, 0.92))

	# 4. Glass outline & skin-specific silhouette accents
	var outline_col := Color(0.68, 0.92, 1.0, 0.85)
	if is_selected:
		outline_col = Color(1.0, 0.92, 0.45, 1.0)
	elif is_hint_highlighted:
		outline_col = Color(0.3, 1.0, 0.72, 1.0)
	elif is_completed:
		outline_col = Color(0.5, 1.0, 0.85, 0.95)

	var stroke := 4.0 if (is_selected or is_hint_highlighted) else 3.0
	_draw_skin_outline(w, h, outline_col, stroke)

	# 5. Specular glass streak
	draw_line(
		Vector2(LIQUID_PADDING_X + 4, LIQUID_TOP_PAD + 6),
		Vector2(LIQUID_PADDING_X + 4, h - LIQUID_BOTTOM_PAD - 14),
		Color(1, 1, 1, 0.25),
		3.0,
		true
	)

	# 6. Completed badge/cap indicator
	if is_completed:
		draw_circle(Vector2(w * 0.5, 10.0), 7.0, Color(0.25, 0.95, 0.65, 0.95))


func _draw_skin_outline(w: float, h: float, col: Color, stroke: float) -> void:
	var left := LIQUID_PADDING_X - 4.0
	var right := w - (LIQUID_PADDING_X - 4.0)
	var top := LIQUID_TOP_PAD - 8.0
	var bottom := h - LIQUID_BOTTOM_PAD + 4.0

	match skin_shape:
		"flask":
			var pts := PackedVector2Array([
				Vector2(w * 0.32, 16.0),
				Vector2(w * 0.32, top),
				Vector2(left - 4.0, bottom - 22.0),
				Vector2(left + 8.0, bottom),
				Vector2(right - 8.0, bottom),
				Vector2(right + 4.0, bottom - 22.0),
				Vector2(w * 0.68, top),
				Vector2(w * 0.68, 16.0),
			])
			draw_polyline(pts, col, stroke, true)
			draw_line(Vector2(w * 0.26, 16.0), Vector2(w * 0.74, 16.0), col, stroke + 1.0, true)
		"amphora":
			var pts := PackedVector2Array([
				Vector2(w * 0.34, 16.0),
				Vector2(w * 0.34, top + 8.0),
				Vector2(left - 5.0, (top + bottom) * 0.5),
				Vector2(left + 12.0, bottom),
				Vector2(right - 12.0, bottom),
				Vector2(right + 5.0, (top + bottom) * 0.5),
				Vector2(w * 0.66, top + 8.0),
				Vector2(w * 0.66, 16.0),
			])
			draw_polyline(pts, col, stroke, true)
			draw_line(Vector2(w * 0.28, 16.0), Vector2(w * 0.72, 16.0), col, stroke + 1.0, true)
		"prism":
			var pts := PackedVector2Array([
				Vector2(left + 8.0, 18.0),
				Vector2(left, top + 10.0),
				Vector2(left, bottom - 12.0),
				Vector2(left + 14.0, bottom),
				Vector2(right - 14.0, bottom),
				Vector2(right, bottom - 12.0),
				Vector2(right, top + 10.0),
				Vector2(right - 8.0, 18.0),
			])
			draw_polyline(pts, col, stroke, true)
			draw_line(Vector2(left + 4.0, 18.0), Vector2(right - 4.0, 18.0), col, stroke + 1.0, true)
		_: # classic_vial
			var pts := PackedVector2Array([
				Vector2(left + 6.0, 18.0),
				Vector2(left + 6.0, top),
				Vector2(left, top + 12.0),
				Vector2(left, bottom - 12.0),
				Vector2(left + 12.0, bottom),
				Vector2(right - 12.0, bottom),
				Vector2(right, bottom - 12.0),
				Vector2(right, top + 12.0),
				Vector2(right - 6.0, top),
				Vector2(right - 6.0, 18.0),
			])
			draw_polyline(pts, col, stroke, true)
			draw_line(Vector2(left + 2.0, 18.0), Vector2(right - 2.0, 18.0), col, stroke + 1.0, true)
