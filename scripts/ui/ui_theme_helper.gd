class_name UIThemeHelper
extends RefCounted
## Shared UI styling, safe-area inset handling, cached gradient backgrounds, and responsive builders.

static var _gradient_cache: Dictionary = {}


## Applies a cached vertical GradientTexture2D onto a Background TextureRect (or tints a ColorRect fallback).
static func apply_theme_background(bg_node: CanvasItem, theme_data: Dictionary) -> void:
	if bg_node == null:
		return
	var theme_id := str(theme_data.get("id", "midnight_aurora"))
	if bg_node is TextureRect:
		if not _gradient_cache.has(theme_id):
			var grad := Gradient.new()
			grad.colors = PackedColorArray([theme_data["top_color"], theme_data["bottom_color"]])
			grad.offsets = PackedFloat32Array([0.0, 1.0])
			var tex := GradientTexture2D.new()
			tex.gradient = grad
			tex.fill_from = Vector2(0.5, 0.0)
			tex.fill_to = Vector2(0.5, 1.0)
			tex.width = 16
			tex.height = 256
			_gradient_cache[theme_id] = tex
		bg_node.texture = _gradient_cache[theme_id]
	elif bg_node is ColorRect:
		bg_node.color = theme_data["top_color"]


## Applies Android/notch safe area margins to a root MarginContainer.
static func apply_safe_area(margin_container: MarginContainer, base_padding: int = 24) -> void:
	if margin_container == null:
		return
	var safe := DisplayServer.get_display_safe_area()
	var win_size := DisplayServer.window_get_size()
	var top_inset := base_padding
	var bottom_inset := base_padding
	var left_inset := base_padding
	var right_inset := base_padding

	if win_size.y > 0 and safe.size.y > 0:
		top_inset = maxi(base_padding, safe.position.y)
		bottom_inset = maxi(base_padding, win_size.y - (safe.position.y + safe.size.y))
		left_inset = maxi(base_padding, safe.position.x)
		right_inset = maxi(base_padding, win_size.x - (safe.position.x + safe.size.x))

	margin_container.add_theme_constant_override("margin_top", top_inset)
	margin_container.add_theme_constant_override("margin_bottom", bottom_inset)
	margin_container.add_theme_constant_override("margin_left", left_inset)
	margin_container.add_theme_constant_override("margin_right", right_inset)


## Returns the currently selected theme dictionary.
static func get_active_theme() -> Dictionary:
	var theme_id := str(SaveManager.data.get("selected_theme", "midnight_aurora"))
	return GameConfig.THEMES.get(theme_id, GameConfig.THEMES["midnight_aurora"])


## Creates a styled StyleBoxFlat for cards or buttons.
static func make_panel_style(bg_color: Color, radius: int = 20, border_color: Color = Color(1, 1, 1, 0.12), border_width: int = 2) -> StyleBoxFlat:
	var sb := StyleBoxFlat.new()
	sb.bg_color = bg_color
	sb.corner_radius_top_left = radius
	sb.corner_radius_top_right = radius
	sb.corner_radius_bottom_left = radius
	sb.corner_radius_bottom_right = radius
	sb.border_color = border_color
	sb.border_width_left = border_width
	sb.border_width_top = border_width
	sb.border_width_right = border_width
	sb.border_width_bottom = border_width
	sb.content_margin_left = 20
	sb.content_margin_right = 20
	sb.content_margin_top = 14
	sb.content_margin_bottom = 14
	return sb


## Styles a Button with normal, hover, pressed, and disabled states.
static func style_button(btn: Button, fill_color: Color, text_color: Color = Color.WHITE, radius: int = 18, font_size: int = 30) -> void:
	if btn == null:
		return
	btn.add_theme_font_size_override("font_size", font_size)
	btn.add_theme_color_override("font_color", text_color)
	btn.add_theme_color_override("font_hover_color", text_color)
	btn.add_theme_color_override("font_pressed_color", text_color)
	btn.add_theme_color_override("font_disabled_color", Color(1, 1, 1, 0.4))

	var normal := make_panel_style(fill_color, radius, Color(1, 1, 1, 0.18), 2)
	var hover := make_panel_style(fill_color.lightened(0.08), radius, Color(1, 1, 1, 0.28), 2)
	var pressed := make_panel_style(fill_color.darkened(0.12), radius, Color(1, 1, 1, 0.15), 2)
	var disabled := make_panel_style(fill_color.darkened(0.45), radius, Color(1, 1, 1, 0.06), 1)

	btn.add_theme_stylebox_override("normal", normal)
	btn.add_theme_stylebox_override("hover", hover)
	btn.add_theme_stylebox_override("pressed", pressed)
	btn.add_theme_stylebox_override("disabled", disabled)
	btn.focus_mode = Control.FOCUS_NONE
