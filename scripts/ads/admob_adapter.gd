class_name AdMobAdapter
extends AdAdapter
## Adapter for the official Poing Studios / Godot AdMob Android plugin (when installed).
## Uses Google official test ad unit IDs during development builds.

const TEST_BANNER_ID := "ca-app-pub-3940256099942544/6300978111"
const TEST_INTERSTITIAL_ID := "ca-app-pub-3940256099942544/1033173712"
const TEST_REWARDED_ID := "ca-app-pub-3940256099942544/5224354917"

var _plugin: Object = null
var _initialized: bool = false
var _use_test_ads: bool = true
var _personalized: bool = false
var _pending_placement: String = ""


func initialize(use_test_ads: bool, personalized_consent: bool) -> void:
	_use_test_ads = use_test_ads
	_personalized = personalized_consent
	if Engine.has_singleton("PoingGodotAdMob"):
		_plugin = Engine.get_singleton("PoingGodotAdMob")
		_initialized = true
	elif Engine.has_singleton("AdMob"):
		_plugin = Engine.get_singleton("AdMob")
		_initialized = true


func is_available() -> bool:
	return _initialized and _plugin != null


func is_rewarded_ready() -> bool:
	if not is_available():
		return false
	if _plugin.has_method("is_rewarded_loaded"):
		return bool(_plugin.call("is_rewarded_loaded"))
	return false


func is_interstitial_ready() -> bool:
	if not is_available():
		return false
	if _plugin.has_method("is_interstitial_loaded"):
		return bool(_plugin.call("is_interstitial_loaded"))
	return false


func show_rewarded(placement: String) -> void:
	if not is_rewarded_ready():
		rewarded_ad_failed.emit(placement, "ad_not_ready")
		return
	_pending_placement = placement
	if _plugin.has_method("show_rewarded"):
		_plugin.call("show_rewarded")
	else:
		rewarded_ad_failed.emit(placement, "plugin_method_missing")


func show_interstitial() -> void:
	if is_interstitial_ready() and _plugin.has_method("show_interstitial"):
		_plugin.call("show_interstitial")
	else:
		interstitial_closed.emit()


func set_banner_visible(visible: bool) -> void:
	if not is_available():
		return
	if visible and _plugin.has_method("show_banner"):
		_plugin.call("show_banner")
	elif not visible and _plugin.has_method("hide_banner"):
		_plugin.call("hide_banner")
