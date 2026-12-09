# CS 61B Fall 2026 — Discussion 03

**SLLists, DLLists, ALists**

Discussion 03: September 14, 2026

Source: <https://fa26.datastructur.es/assets/discussions/cs61b-fa26-disc03.pdf>

---

## 1 Cardinal Directions (Lecture 7)

Draw the box-and-pointer diagram that results from running the following code. A `DLLStringNode` is similar to a `Node` in a `DLList`. It has 3 instance variables: `prev`, `s`, and `next`. You may write each String inside the `s` box rather than drawing an arrow from `s` to a String.

```java
public class DLLStringNode {
    DLLStringNode prev;
    String s;
    DLLStringNode next;

    public DLLStringNode(DLLStringNode prev, String s, DLLStringNode next) {
        this.prev = prev;
        this.s = s;
        this.next = next;
    }

    public static void main(String[] args) {
        DLLStringNode L = new DLLStringNode(null, "eat", null);
        L = new DLLStringNode(null, "bananas", L);
        L = new DLLStringNode(null, "never", L);
        L = new DLLStringNode(null, "sometimes", L);
        DLLStringNode M = L.next;
        DLLStringNode R = new DLLStringNode(null, "shredded", null);
        R = new DLLStringNode(null, "wheat", R);
        R.next.next = R;
        M.next.next.next = R.next;
        L.next.next = L.next.next.next;

        /* Optional practice below. */

        L = M.next;
        M.next.next.prev = R;
        L.prev = M;
        L.next.prev = L;
        R.prev = L.next.next;
    }
}
```

### 必做

画到 `L.next.next = L.next.next.next;` 为止，不要把 Optional practice 下面的语句算进去。

```mermaid
flowchart LR
    L(["L"]) --> N1["sometimes"] -->|"next"| N2["never"] -->|"next"| N3["eat"] 
    M(["M"]) --> N2
    R(["R"]) --> N4["wheat"] -->|"next"| N5["shredded"] -->|"next"| N4
    N3 -->|"next"| N4
```

### 选做

把 Optional practice 下面的语句也执行完，再画一张最终的图。

```mermaid
flowchart LR
    L(["L"]) -->|"next"| N1["eat"] -->|"next"| N2["shredded"] -->|"next"| N3["wheat"] -->|"next"| N2
    M(["M"]) -->|"next"| N4["never"] -->|"next"| N1
    R(["R"]) --> N3
    N1 -->|"prev"| N4
    N2 -->|"prev"| N3
    N3 -->|"prev"| N3 
```

---

## 2 In Circles (Lecture 8)

Consider an `ArrayDeque` with state shown below.

```text
┌───────────┬───┐
│ items     │   │──┐
│ nextFirst │ 4 │  │
│ nextLast  │ 2 │  │
│ size      │ 5 │  │
└───────────┴───┘  │
                   ▼
         ┌───┬───┬───┬───┬───┬───┬───┬───┐
         │ n │ y │   │   │   │ s │ u │ n │
         └───┴───┴───┴───┴───┴───┴───┴───┘
           0   1   2   3   4   5   6   7
```

### (a)

What abstract list of elements does this data structure represent? Write them out from first to last. How do you know, i.e. what invariant do you have in mind?

 s, u, n, n, y
 nextFirrst and nextLast

### 另一份 ArrayDeque

Consider a completely new `ArrayDeque`. It's looking pretty cozy in that backing array!

```text
┌───────────┬───┐
│ items     │   │──┐
│ nextFirst │ 5 │  │
│ nextLast  │ 6 │  │
│ size      │ 8 │  │
└───────────┴───┘  │
                   ▼
         ┌───┬───┬───┬───┬───┬───┬───┬───┐
         │ t │ b │ r │ e │ a │ k │ o │ u │
         └───┴───┴───┴───┴───┴───┴───┴───┘
           0   1   2   3   4   5   6   7
```

### (b)

What list of elements does this new object represent? Write them out from first to last. Note: If your invariant from part (a) was well written, this should help you avoid mistakes.

o, u, t, b, r, e, a, k

### (c)

Draw what the backing array would look like after calling `addLast("s")` on this data structure. What would `nextFirst`, `nextLast`, and `size` be equal to? There is more than one correct solution.

Assume this data structure uses a scaling factor of 2.

```text
┌───────────┬────┐
│ items     │    │──┐
│ nextFirst │    │  │
│ nextLast  │    │  │
│ size      │    │  │
└───────────┴────┘  │
                    ▼
   ┌───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┬───┐
   │ t │ b │ r │ e │ a │ k │ s │   │   │   │   │   │   │   │ o │ u │
   └───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┴───┘
     0   1   2   3   4   5   6   7   8   9  10  11  12  13  14  15
```

**nextFirst：** 13

**nextLast：** 7

**size：** 9

---

## 3 Off to the Races (Lecture 7)

Consider the following Lists, using the `SLList`, `DLList`, and `AList` classes as implemented in lecture. As a reminder,

- `SLList` is a singly-linked list with a sentinel.
- `DLList` is a circular doubly-linked lists with a sentinel.
- `AList` is an array list with dynamic resizing.

```java
public SLList clementineSurprise = new SLList();
public DLList superstitionalRealism = new DLList();
public AList jovialMerryment = new AList();
```

Assume that each list contains 1000 items. For each set of blocks of code below, circle the one that you'd expect to run faster and briefly explain why.
### (a)

```java
for (int i = 0; i < 100; i += 1) {
    clementineSurprise.addLast();
}
```

```java
for (int i = 0; i < 200; i += 1) {
    superstitionalRealism.addLast();
}
```

**更快的是：** superstitionalRealism

**原因：** DLL takes $O(N)$ while SLL takes $O(N^2)$

### (b)

```java
for (int i = 0; i < 900; i += 1) {
    jovialMerryment.removeLast();
}
```

```java
for (int i = 0; i < 200; i += 1) {
    clementineSurprise.removeLast();
}
```

**更快的是：** jovialMerryment

**原因：**  AL takes $O(N)$ while SLL takes $O(N^2)$

### (c)

```java
for (int i = 0; i < 300; i += 1) {
    superstitionalRealism.get(i);
}
```

```java
for (int i = 0; i < 300; i += 1) {
    jovialMerryment.get(i);
}
```

**更快的是：** jovialMerryment
 
**原因：** AL takes $O(N)$ while DLL takes $O(N^2))$

### (d)

Imagine that we add a `last` pointer to our `SLList` class that keeps track of the last element of the list. We then modify `addLast` and `removeLast` to access `last` and update it accordingly. Which of your answers, if any, will change, and why?

**你的答案：** addLast: same speed as DLL  which is $O(N)$ to get number of N items
		removeLast: slower anyway because it doesn't know where its prev is 


## 4 Remove Duplicates (Lecture 7)

Using the simplified `DLList` class defined below, implement the `removeDuplicates` method. `removeDuplicates` should remove all duplicate items from the `DLList`. For example, if our initial list is `[8, 4, 4, 6, 4, 10, 12, 12]`, our final list should be `[8, 4, 6, 10, 12]`. You may **not** assume that duplicate items are grouped together, or that the list is sorted! Do not worry about efficiency.

```java
public class DLList {
    Node sentinel;
    public DLList() { // Constructor not shown... }
    public class Node { int item; Node prev; Node next; }
    public void removeDuplicates() {
        Node ref = sentinel.next;
        Node checker;

        while (ref != sentinel) {
            checker = ref.next;
            while (checker != sentinel) {
                if (checker.item == ref.item) {
                    Node checkerPrev = checker.prev;
                    Node checkerNext = checker.next;
                    checkerPrev.next = checkerNext;
                    checkerNext.prev = checkerPrev;
                }
                checker = checker.next;
            }
            ref = ref.next;
        }
    }
}
```

