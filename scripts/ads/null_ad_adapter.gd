class_name NullAdAdapter
extends AdAdapter
## Safe offline/fallback adapter when no AdMob Android plugin is installed.
## Never simulates fake ad completions or fake purchases.


func is_available() -> bool:
	return false


func show_rewarded(placement: String) -> void:
	rewarded_ad_failed.emit(placement, "ad_service_unavailable")


func show_interstitial() -> void:
	interstitial_closed.emit()
