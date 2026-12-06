extends Control
## Animated splash/boot screen that initializes core systems and transitions to Home.

@onready var logo_container: VBoxContainer = $CenterContainer/LogoContainer
@onready var progress_bar: ProgressBar = $CenterContainer/LogoContainer/ProgressBar
@onready var status_label: Label = $CenterContainer/LogoContainer/StatusLabel


func _ready() -> void:
	logo_container.modulate.a = 0.0
	var tween := create_tween()
	tween.tween_property(logo_container, "modulate:a", 1.0, 0.35)
	tween.parallel().tween_property(progress_bar, "value", 60.0, 0.4)
	await tween.finished

	status_label.text = "Loading 1,000 levels..."
	LevelManager.load_levels()

	var finish_tween := create_tween()
	finish_tween.tween_property(progress_bar, "value", 100.0, 0.25)
	await finish_tween.finished

	status_label.text = "Ready"
	await get_tree().create_timer(0.15).timeout
	SceneManager.go_to("home", false)
