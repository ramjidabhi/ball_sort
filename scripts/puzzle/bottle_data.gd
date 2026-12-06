class_name BottleData
extends RefCounted
## Pure data model representing a single liquid bottle independent of visual nodes.

var capacity: int = 4
var layers: PackedInt32Array = PackedInt32Array()


func _init(p_capacity: int = 4, p_layers: PackedInt32Array = PackedInt32Array()) -> void:
	capacity = maxi(1, p_capacity)
	layers = p_layers.duplicate()


## Returns true if the bottle contains no liquid layers.
func is_empty() -> bool:
	return layers.is_empty()


## Returns true if the bottle is filled to capacity.
func is_full() -> bool:
	return layers.size() >= capacity


## Returns the number of empty slots remaining in the bottle.
func free_space() -> int:
	return maxi(0, capacity - layers.size())


## Returns the color ID at the top of the bottle, or -1 if empty.
func top_color() -> int:
	if layers.is_empty():
		return -1
	return layers[layers.size() - 1]


## Returns the number of contiguous layers at the top sharing the top color.
func top_group_count() -> int:
	if layers.is_empty():
		return 0
	var top := layers[layers.size() - 1]
	var count := 0
	for i in range(layers.size() - 1, -1, -1):
		if layers[i] == top:
			count += 1
		else:
			break
	return count


## Returns true if all layers in the bottle have the same color (or bottle is empty).
func is_uniform() -> bool:
	if layers.size() <= 1:
		return true
	var first := layers[0]
	for i in range(1, layers.size()):
		if layers[i] != first:
			return false
	return true


## Returns true if the bottle is completely full with a single uniform color.
func is_completed() -> bool:
	return is_full() and is_uniform()


## Returns true if the bottle is either empty or completely solved.
func is_settled() -> bool:
	return is_empty() or is_completed()


## Returns true if this bottle can accept at least 1 unit of color_id.
func can_accept(color_id: int) -> bool:
	if color_id < 0 or is_full():
		return false
	if is_empty():
		return true
	return top_color() == color_id


## Pushes amount layers of color_id onto the top of the bottle.
func push_color(color_id: int, amount: int) -> void:
	for _i in range(amount):
		if layers.size() < capacity:
			layers.append(color_id)


## Pops amount layers from the top of the bottle and returns the popped color ID.
func pop_top(amount: int) -> int:
	if layers.is_empty() or amount <= 0:
		return -1
	var popped_color := top_color()
	var remove_count := mini(amount, layers.size())
	layers.resize(layers.size() - remove_count)
	return popped_color


## Creates a deep copy of this BottleData.
func duplicate_bottle() -> BottleData:
	return BottleData.new(capacity, layers)


## Converts layers to a plain Array of ints for JSON serialization.
func to_array() -> Array[int]:
	var out: Array[int] = []
	out.resize(layers.size())
	for i in range(layers.size()):
		out[i] = layers[i]
	return out


## Creates a BottleData from an Array of color IDs.
static func from_array(arr: Array, p_capacity: int = 4) -> BottleData:
	var packed := PackedInt32Array()
	for v in arr:
		packed.append(int(v))
	return BottleData.new(p_capacity, packed)


## Returns a compact string representation used for canonical state hashing.
func to_key() -> String:
	if layers.is_empty():
		return "_"
	var parts := PackedStringArray()
	for c in layers:
		parts.append(str(c))
	return ",".join(parts)
