package cohorthub.data;

import cohorthub.model.CohortItem;

/**
 * A growing array of Cohort Hub items (lectures or assignments).
 * Written by hand with a plain array (no ArrayList) to practise array algorithms:
 * adding with resizing, removing with shifting, searching and sorting.
 */
public class ItemArray<T extends CohortItem> {

    private CohortItem[] items = new CohortItem[4];
    private int count = 0;

    public int size() {
        return count;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        checkIndex(index);
        return (T) items[index];
    }

    /** Adds an item at the end. When the array is full, a new array twice as big is created. */
    public void add(T item) {
        if (findIndexById(item.getId()) != -1) {
            throw new IllegalArgumentException("id " + item.getId() + " is already used");
        }
        if (count == items.length) {
            CohortItem[] bigger = new CohortItem[items.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = items[i];
            }
            items = bigger;
        }
        items[count] = item;
        count++;
    }

    /** Replaces the item at the given position. */
    public void set(int index, T item) {
        checkIndex(index);
        items[index] = item;
    }

    /** Removes an item and shifts the items after it one place to the left. */
    public void remove(int index) {
        checkIndex(index);
        for (int i = index; i < count - 1; i++) {
            items[i] = items[i + 1];
        }
        count--;
        items[count] = null;
    }

    public void clear() {
        items = new CohortItem[4];
        count = 0;
    }

    /** Linear search by id. Returns -1 if not found. */
    public int findIndexById(int id) {
        for (int i = 0; i < count; i++) {
            if (items[i].getId() == id) {
                return i;
            }
        }
        return -1;
    }

    /** The next free id: the biggest id + 1. */
    public int nextId() {
        int max = 0;
        for (int i = 0; i < count; i++) {
            if (items[i].getId() > max) {
                max = items[i].getId();
            }
        }
        return max + 1;
    }

    /** Insertion sort with a rule that says which of two items comes first. */
    public void sort(java.util.Comparator<T> order) {
        for (int i = 1; i < count; i++) {
            T current = get(i);
            int j = i - 1;
            while (j >= 0 && order.compare(get(j), current) > 0) {
                items[j + 1] = items[j];
                j--;
            }
            items[j + 1] = current;
        }
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= count) {
            throw new IndexOutOfBoundsException("index " + index + " is outside 0.." + (count - 1));
        }
    }
}
