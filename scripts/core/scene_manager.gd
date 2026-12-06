extends Node
## Manages screen transitions, Android back-button navigation, and lifecycle pause/resume.

const SCENES := {
	"boot": "res://scenes/boot/boot_screen.tscn",
	"home": "res://scenes/menu/home_screen.tscn",
	"level_select": "res://scenes/level_select/level_select_screen.tscn",
	"gameplay": "res://scenes/gameplay/gameplay_screen.tscn",
	"settings": "res://scenes/settings/settings_screen.tscn",
	"shop": "res://scenes/shop/shop_screen.tscn",
}

var current_screen: String = "boot"
var selected_level_id: int = 1
var _history_stack: Array[String] = []
var _transition_layer: CanvasLayer
var _fade_rect: ColorRect
var _is_transitioning: bool = false


func _ready() -> void:
	_setup_transition_overlay()
	get_tree().set_auto_accept_quit(false)


func _notification(what: int) -> void:
	match what:
		NOTIFICATION_WM_GO_BACK_REQUEST:
			handle_back_button()
		NOTIFICATION_APPLICATION_PAUSED:
			SaveManager.save_game()
		NOTIFICATION_WM_CLOSE_REQUEST:
			SaveManager.save_game()
			get_tree().quit()


func _setup_transition_overlay() -> void:
	_transition_layer = CanvasLayer.new()
	_transition_layer.layer = 100
	add_child(_transition_layer)

	_fade_rect = ColorRect.new()
	_fade_rect.color = Color(0.05, 0.06, 0.14, 0.0)
	_fade_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_fade_rect.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
	_transition_layer.add_child(_fade_rect)


## Navigates to a named screen with a smooth fade transition.
func go_to(screen_name: String, push_history: bool = true) -> void:
	if not SCENES.has(screen_name) or _is_transitioning:
		return
	if push_history and current_screen != "boot" and current_screen != screen_name:
		_history_stack.append(current_screen)

	var reduced := bool(SaveManager.get_setting("reduced_animation", false))
	if reduced:
		_switch_scene_immediate(screen_name)
		return

	_is_transitioning = true
	_fade_rect.mouse_filter = Control.MOUSE_FILTER_STOP
	var tween := create_tween()
	tween.tween_property(_fade_rect, "color:a", 1.0, 0.14)
	await tween.finished

	_switch_scene_immediate(screen_name)

	var tween_in := create_tween()
	tween_in.tween_property(_fade_rect, "color:a", 0.0, 0.16)
	await tween_in.finished
	_fade_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_is_transitioning = false


func play_level(level_id: int) -> void:
	selected_level_id = clampi(level_id, 1, GameConfig.TOTAL_LEVELS)
	go_to("gameplay")


func handle_back_button() -> void:
	if current_screen == "gameplay":
		EventBus.popup_requested.emit("pause", {})
		return
	if not _history_stack.is_empty():
		var prev: String = _history_stack.pop_back()
		go_to(prev, false)
	elif current_screen != "home":
		go_to("home", false)


func _switch_scene_immediate(screen_name: String) -> void:
	current_screen = screen_name
	get_tree().change_scene_to_file(SCENES[screen_name])
	EventBus.screen_changed.emit(screen_name)
