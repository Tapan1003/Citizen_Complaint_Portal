package complaintds;


public class MyHashMap<K, V> {

    private static class Entry<K, V> {
        K key;
        V value;
        Entry<K, V> next;
        Entry(K key, V value) { this.key = key; this.value = value; }
    }

    private Entry<K, V>[] buckets;
    private int size;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public MyHashMap() {
        buckets = new Entry[16];
    }

    private int indexFor(K key) {
        return Math.abs(key.hashCode()) % buckets.length;
    }

    /** Insert or update a key/value pair. */
    public void put(K key, V value) {
        int i = indexFor(key);
        for (Entry<K, V> e = buckets[i]; e != null; e = e.next) {
            if (e.key.equals(key)) { e.value = value; return; }   // update existing
        }
        Entry<K, V> head = new Entry<>(key, value);   // add new at front of chain
        head.next = buckets[i];
        buckets[i] = head;
        size++;
    }

    /** Return the value for a key, or null if absent. */
    public V get(K key) {
        int i = indexFor(key);
        for (Entry<K, V> e = buckets[i]; e != null; e = e.next) {
            if (e.key.equals(key)) return e.value;
        }
        return null;
    }

    public boolean containsKey(K key) { return get(key) != null; }

    /** Remove a key if present. */
    public void remove(K key) {
        int i = indexFor(key);
        Entry<K, V> prev = null;
        for (Entry<K, V> e = buckets[i]; e != null; prev = e, e = e.next) {
            if (e.key.equals(key)) {
                if (prev == null) buckets[i] = e.next;
                else prev.next = e.next;
                size--;
                return;
            }
        }
    }

    public int size() { return size; }
}
