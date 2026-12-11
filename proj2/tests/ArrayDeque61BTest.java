import jh61b.utils.Reflection;
import org.eclipse.jetty.plus.jndi.Link;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Deque;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;

/** Performs some basic linked list tests. */
public class ArrayDeque61BTest {

    @Test
    /* In this test, we add three elements to verify that addFirst works correctly. */
    public void addFirstTestBasic() {
        Deque61B<String> lld1 = new ArrayDeque61B<>();

        lld1.addFirst("back"); // after this call we expect: ["back"]
        lld1.addFirst("middle"); // after this call we expect: ["middle", "back"]
        lld1.addFirst("front"); // after this call we expect: ["front", "middle", "back"]

        assertThat(lld1.toList()).containsExactly("front", "middle", "back").inOrder();
    }

    // Below, you'll write your own tests for ArrayDeque61B.
    @Test
    /* Check that you can call addFirst on an empty deque */
    public void add_first_from_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        assertThat(d.toList()).containsExactly(1);
    }

    @Test
    /* Check that you can call addLast on an empty deque */
    public void add_last_from_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addLast(1);
        assertThat(d.toList()).containsExactly(1);
    }

    @Test
    /* Check that you can call addFirst on a non-empty deque */
    public void add_first_nonempty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addLast(1);
        d.addFirst(2);
        assertThat(d.toList()).containsExactly(2, 1).inOrder();
    }

    @Test
    /* Check you can call addLast on a non-empty deque */
    public void add_last_nonempty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addLast(1);
        d.addLast(2);
        assertThat(d.toList()).containsExactly(1, 2).inOrder();
    }

    @Test
    /* Check that toList still works with empty ArrayDeque61B */
    public void to_list_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        assertThat(d.toList()).isEmpty();
    }

    @Test
    /* Check that toList works with non-empty ArrayDeque61B */
    public void to_list_nonempty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        assertThat(d.toList()).containsExactly(2, 1).inOrder();
    }

    @Test
    /* Add elements to a deque and remove them all, then check that addFirst still works.*/
    public void add_first_after_remove_to_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        d.removeFirst();
        d.removeFirst();
        d.addFirst(1);
        assertThat(d.toList()).containsExactly(1);
    }

    @Test
    /* Add elements to a deque and remove them all, then check that addLast still works */
    public void add_last_after_remove_to_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        d.removeFirst();
        d.removeFirst();
        d.addLast(1);
        assertThat(d.toList()).containsExactly(1);
    }

    @Test
    /* Basic check that removeFirst works. Ensure your deque has at least three elements
     * before removing */
    public void remove_first() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(2);
        d.addFirst(1);
        d.addLast(3);
        d.removeFirst();
        assertThat(d.toList()).containsExactly(2, 3).inOrder();
    }

    @Test
    /* Basic check that removeLast works. Ensure your deque has at least three
     * elements before removing */
    public void remove_last() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(2);
        d.addFirst(1);
        d.addLast(3);
        d.removeLast();
        assertThat(d.toList()).containsExactly(1, 2).inOrder();
    }

    @Test
    /* Add some elements to a deque and remove all of them except one. Check that
     * removeFirst works. */
    public void remove_first_to_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(2);
        d.addFirst(1);
        d.addLast(3);
        d.removeFirst();
        d.removeFirst();
        d.removeFirst();
        assertThat(d.toList()).isEmpty();
    }

    @Test
    /* Add some elements to a deque and remove all of them except one. Check that
     * removeLast works */
    public void remove_last_to_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(2);
        d.addFirst(1);
        d.addLast(3);
        d.removeLast();
        d.removeLast();
        d.removeLast();
        assertThat(d.toList()).isEmpty();
    }

    @Test
    /* Add some elements to a deque and remove all of them except two. Check that
     * removeFirst works. */
    public void remove_first_to_one() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(101);
        d.addFirst(102);
        d.addLast(301);
        d.removeFirst();
        assertThat(d.toList()).containsExactly(101, 301).inOrder();
    }

    @Test
    /* Add some elements to a deque and remove all of them except two. Check that
     * removeLast works */
    public void remove_last_to_one() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(101);
        d.addFirst(102);
        d.addLast(301);
        d.removeLast();
        assertThat(d.toList()).containsExactly(102, 101).inOrder();
    }

    @Test
    /* Check that getFirst works on an empty deque */
    public void get_first_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        assertThat(d.getFirst()).isEqualTo(null);
    }

    @Test
    /* Check that getLast works on an empty deque */
    public void get_last_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        assertThat(d.getLast()).isEqualTo(null);
    }

    @Test
    /* Check that getFirst returns the first element on a non-empty deque */
    public void get_first_valid() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        d.addFirst(3);
        assertThat(d.getFirst()).isEqualTo(3);
    }

    @Test
    /* Check that getLast returns the last element on a non-empty deque */
    public void get_last_valid() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addLast(1);
        d.addLast(2);
        d.addLast(3);
        assertThat(d.getLast()).isEqualTo(3);
    }

    @Test
    /* Check that get works on a valid index */
    public void get_valid() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addLast(2);
        d.addLast(5);
        d.addFirst(1);
        assertThat(d.get(1)).isEqualTo(2);
    }

    @Test
    /* Check for get intended behavior on a large, out of bounds index. */
    public void get_oob_large() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        assertThat(d.get(1)).isEqualTo(null);
    }

    @Test
    /* Check for get intended behavior on a negative index */
    public void get_oob_neg() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        assertThat(d.get(-1)).isEqualTo(null);
    }

    @Test
    /* Check that size works */
    public void size() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        d.addFirst(3);
        assertThat(d.size()).isEqualTo(3);
    }

    @Test
    /* Add elements to a deque and remove them all, then check that size still works */
    public void size_after_remove_to_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        d.addFirst(2);
        d.addFirst(3);
        d.removeLast();
        d.removeFirst();
        d.removeLast();
        assertThat(d.size()).isEqualTo(0);
    }

    @Test
    /* Remove from an empty deque, then check for size intended output. */
    public void size_after_remove_from_empty() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.removeLast();
        assertThat(d.size()).isEqualTo(0);
    }

    @Test
    /* Check that isEmpty works on an empty deque. */
    public void is_empty_true() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        assertThat(d.isEmpty()).isTrue();
    }

    @Test
    /*Check that isEmpty works on a non-empty deque. */
    public void is_empty_false() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        d.addFirst(1);
        assertThat(d.isEmpty()).isFalse();
    }

    @Test
    /* check the expansion works find */
    public void expansionTest1() {
        ArrayDeque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 1; i <= 9; ++i) {
            d.addLast(i);
        }
        assertThat(d.size()).isEqualTo(9);
        assertThat(d.getCapacity()).isEqualTo(16);
        assertThat(d.getTailPos()).isEqualTo(0);
        assertThat(d.getHeadPos()).isEqualTo(8);
        assertThat(d.getFirst()).isEqualTo(1);
        assertThat(d.getLast()).isEqualTo(9);
    }

    @Test
    public void expansionTest2() {
        ArrayDeque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 0; i < 5; ++i) {
            d.addLast(i);
        }
        for (int i = 0; i < 5; ++i) {
            d.addFirst(i);
        }
        assertThat(d.size()).isEqualTo(10);
        assertThat(d.getCapacity()).isEqualTo(16);
        assertThat(d.getHeadPos()).isEqualTo(6);
        assertThat(d.getTailPos()).isEqualTo(15);
        assertThat(d.getFirst()).isEqualTo(4);
        assertThat(d.getLast()).isEqualTo(4);
    }

    @Test
    /* Check that addFirst works when called on a full underlying array */
    public void add_first_trigger_resize() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 1; i <= 8; ++i) {
            d.addLast(i);
        }
        d.addFirst(9);
        assertThat(d.size()).isEqualTo(9);
        assertThat(d.getFirst()).isEqualTo(9);
        assertThat(d.getLast()).isEqualTo(8);
    }

    @Test
    /* Check that addLast works when called on a full underlying array */
    public void add_last_trigger_resize() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 1; i <= 8; ++i) {
            d.addLast(i);
        }
        d.addLast(9);
        assertThat(d.size()).isEqualTo(9);
        assertThat(d.getFirst()).isEqualTo(1);
        assertThat(d.getLast()).isEqualTo(9);
    }

    @Test
    /* Called when usage factor is <= 25% and array size > 8.
     * Checks that the array resizes appropriately.
     */
    public void remove_last_trigger_resize() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 0; i < 5; ++i) {
            d.addLast(i);
        }
        for (int i = 0; i < 5; ++i) {
            d.addFirst(i);
        }
        assertThat(d.size()).isEqualTo(10);
        for (int i = 0; i < 7; ++i) {
            d.removeLast();
        }
        assertThat(d.size()).isEqualTo(3);
        assertThat(d.getFirst()).isEqualTo(4);
        assertThat(d.getLast()).isEqualTo(2);
    }

    @Test
    /* Called when usage factor is <= 25% and array size > 8.
     * Checks that the array resizes appropriately.
     */
    public void remove_first_trigger_resize() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 0; i < 5; ++i) {
            d.addLast(i);
        }
        for (int i = 0; i < 5; ++i) {
            d.addFirst(i);
        }
        assertThat(d.size()).isEqualTo(10);
        for (int i = 0; i < 7; ++i) {
            d.removeFirst();
        }
        assertThat(d.size()).isEqualTo(3);
        assertThat(d.getFirst()).isEqualTo(2);
        assertThat(d.getLast()).isEqualTo(4);
    }

    @Test
    /* Trigger a resize up and then a resize down in the same test.*/
    public void resize_up_and_resize_down() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 0; i < 5; ++i) {
            d.addLast(i);
        }
        for (int i = 0; i < 5; ++i) {
            d.addFirst(i);
        }
        assertThat(d.size()).isEqualTo(10);
        assertThat(d.getFirst()).isEqualTo(4);
        assertThat(d.getLast()).isEqualTo(4);
        for (int i = 0; i < 4; ++i) {
            d.removeLast();
        }
        for (int i = 0; i < 3; ++i) {
            d.removeFirst();
        }
        assertThat(d.size()).isEqualTo(3);
        assertThat(d.getFirst()).isEqualTo(1);
        assertThat(d.getLast()).isEqualTo(0);
    }




}
