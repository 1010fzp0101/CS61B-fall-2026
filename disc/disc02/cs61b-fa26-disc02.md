****# CS 61B Fall 2026 — Discussion 02

**Testing, SLLists, IntLists**

Discussion 02: September 8, 2026

Source: <https://fa26.datastructur.es/assets/discussions/cs61b-fa26-disc02.pdf>

横线 `________` 是原卷上的填空，直接改掉即可。第 1 题用 Mermaid 画 box-and-pointer：在 mermaid 代码块里改节点和箭头，预览就会画出图。

---

## 1 Boxes and Pointers (Lecture 4)

Draw a box and pointer diagram to represent the `IntList`s `L1`, `L2`, and `L3` after each statement.

```java
IntList L1 = IntList.list(1, 2, 3);
IntList L2 = new IntList(4, L1.rest);
L2.rest.first = 13;
L1.rest.rest.rest = L2;
IntList L3 = IntList.list(50);
L2.rest.rest = L3;
```

每一小段下面是一张 Mermaid 图。方框是结点，圆角框是变量名，箭头是指针，`null` 用圆形。两个变量指向同一个结点时，两条箭头用同一个节点名。

语法示例（不是本题）：

```mermaid
flowchart LR
    P(["P"]) --> N1["first: 7"]
    N1 --> N2["first: 8"]
    N2 --> NUL(("null"))
```

在编辑器里打开 Markdown 预览即可看到图。VS Code 若预览里没有图，安装扩展 Markdown Preview Mermaid Support。GitHub 和 Obsidian 直接支持。


```mermaid
flowchart LR
L1(["L1"]) --> N1["1"] --> N2["13"] --> N3["50"]
L2(["L2"]) --> N4["4"] --> N2
N5["3"] --> N4
L3(["L3"]) --> N3
```

---

## 2 Replace (Lecture 4)

### (a)

Fill in the `IntList` method `static void replace(IntList L, int a, int b)` below. Your implementation should be destructive (modifies the list in place) and iterative (does not use recursion).

```java
public class IntList {
    public int first;
    public IntList rest;

    /** Replaces all instances of a with b in L.
     * Modfies the passed list. Non-recursive.
     */
    public static void replace(IntList L, int a, int b) {
        IntList p = L;

        while (p != null) {
            if (p.first == a) {
	            p.first = b;
	        }
	        p = p.rest;
        }
    }
}
```

The comment typo `Modfies` is in the original handout.

### (b)

Fill in the method `static IntList replace(IntList L, int a, int b)` below. Your implementation should be non-destructive (does not modify the invoked list) and recursive.

```java
public class IntList {
    public int first;
    public IntList rest;

    /** Returns a copy of the provided list but with all occurrences
     * of a replaced by b. Does not modify the current list. Recursive.
     */
    public static IntList replace(IntList L, int a, int b) {
        if (L == null) {
            return null;
        }

        if (L.first == a) {
            return new IntList(b, replace(L.rest, a, b));
        } else {
            return new IntList(L.first, replace(L.rest, a, b)));
        }
    }
}
```

### (c)

Lastly, write a destructive, recursive version of `replace` below:

```java
/** Replaces all occurrences of a with b. Modifies the current list. Recursive. */
public static void replace(IntList L, int a, int b) {
    if (L == null) {
        retrun;
    }

    if (L.first == a) {
        L.first = b;
    }

    return replace(L.rest, a, b);
}
```

---

## 3 Reversals (Lecture 5)

In this problem, we are trying to implement a `reverseString` method. This method takes in a string and reverses it.

```java
public static String reverseString(String s) {
    // Implementation to be filled in
    StringBuilder sb = new StringBUilder();
    for (int i = s.size() - 1; i >= 0; --i) {
	    sb.append(s.charAt(i));
    }
    return sb.toString();
}
```

### (a)

For each of the test cases we have written below, write down whether it is correct, and briefly explain why it is or isn't useful.

Some questions to guide your thinking: Does the test case actually test the method `reverseString`? Does it test the method with a variety of inputs? Does it test edge cases?

```java
assertThat("hello world").isEqualTo("dlrow olleh");
False
```

**Your answer:**

```java
assertThat(reverseString("Hello")).isEqualTo("olleH");
True
```

**Your answer:**

```java
assertThat(reverseString(1234)).isEqualTo(4321);
Flase
```

**Your answer:**

```java
assertThat(reverseString("@#_!")).isEqualTo("!_#@");
True
```

**Your answer:**

```java
assertThat(reverseString("")).isEqualTo("");
True
```

**Your answer:**

### (b)

Consider the following implementation for `reverseString`:

```java
public static String reverseString(String s) {
    return s.substring(1) + s.charAt(0);
}
```

For reference, `substring(i)` returns a substring that begins with the character at the specified index and extends to the end of this string. `charAt(i)` returns the character at index `i`.

If the index is out of bounds, then an `IndexOutOfBoundsException` is thrown, and the program errors.

```java
s = "Circle";
s.substring(2);              // Returns "rcle"
s.charAt(1);                 // Returns 'i'
s.substring(2) + s.charAt(1) // Returns "rclei"
s.substring(6)               // Errors!
```

Some of the test cases from the previous part are replicated below. Write down what our method would return (could be an error), and determine whether each of these would pass for our implementation.

```java
assertThat(reverseString("Hello")).isEqualTo("olleH");
```

**Returns:** elloH

**Passes?** No

```java
assertThat(reverseString("")).isEqualTo("");
```

**Returns:** error
 
**Passes?** No

```java
assertThat(reverseString("baaaa")).isEqualTo("aaaab");
```

**Returns:** aaaab
 
 **Passes?** Yes

### (c)

Write a correct implementation for `reverseString`. You may not need all lines provided.

Hint: use `charAt(i)`, which takes in an integer and returns the character at that index. Remember that strings are 0-indexed, so the last character of a string `s` is `s.charAt(s.length() - 1)`.

```java
public static String reverseString(String str) {
    StringBuilder sb = new StringBUilder();
    for (int i = str.size() - 1; i >= 0; --i) {
	    sb.append(str.charAt(i));
    }
    return sb.toString();
}
```

---

## 4 Insert (Lecture 6)

Implement the `SLList.insert` method which takes in an `int x` and an `int position`. It inserts `x` at the given position.

For example:

- If the `SLList` is `5 → 6 → 2`, then `insert(10, 1)` results in `5 → 10 → 6 → 2`.
- If the `SLList` is `5 → 6 → 2`, `insert(10, 7)` results in `5 → 6 → 2 → 10`.

Assume that `position` is a non-negative integer. For an easier challenge, assume `position` is between `0` and `this.size() + 1`. For a bigger challenge, if `position` is less than `0` or greater than `this.size()`, then insert at the leftmost or rightmost end, respectively.

```java
public class SLList {
    private class IntNode {
        public int item;
        public IntNode next;

        public IntNode(int item, IntNode next) {
            this.item = item;
            this.next = next;
        }
    }

    private IntNode sentinel;
    public int size;

    public void addFirst(int x) {
        sentinel.next = new IntNode(x, sentinel.next);
        size += 1;
    }

    public void insert(int x, int position) {
        IntNode n = sentinel;
        if (position < 0) {
			position = 0;
        } 
        
        if (position >= size) {
	        position = size - 1;
        }

        for (int i = 0; i < position; ++i) {
            n = n.next;
        }

        n.next = new IntNode(x, n.next);
        size++;
    }
}
```

---

## 5 Stair Repair (Extra Exam-Level Practice) (Lecture 4)

from Summer 2026 Midterm 1

Dawn is on a hiking trail, and she needs your help fixing some broken stairs.

An integer sequence with one or more elements is called a *stair* if each element (after the first element) is one more, one less, or equal to the previous element.

Implement `stairify`, a method that adds nodes to an `IntList` to make the resulting sequence a stair.

`stairify` does not remove or modify any elements.

If the sequence is already a stair, `stairify` does nothing.

### Examples of Stairs

| Sequence | |
| --- | --- |
| `[0, 1, 2, 3, 4, 3, 2]` | Is a stair |
| `[-4, -3, -2, -2]` | Is a stair |
| `[9]` | Is a stair |
| `[2, 5, 3]` | Is not a stair |

### Examples of stairify

| Before stairify | After stairify |
| --- | --- |
| `[2, 5, 3]` | `[2, 3, 4, 5, 4, 3]` |
| `[2, 4, 4, 3]` | `[2, 3, 4, 4, 3]` |
| `[2, 3, 4, 5]` | `[2, 3, 4, 5]` |

```java
public class IntList {
    public int item;
    public IntList next;

    public IntList(int item, IntList next) {
        this.item = item;
        this.next = next;
    }

    public IntList stairify() {
        if (next != null) {
            int difference = next.item - item;
            if (difference > 1) {
                this.next = new IntList(item + 1, this.next);
            } else if (difference < -1) {
                this.next = new IntList(item - 1, this.next);
            }

            next.stairify();
        }

        return this;
    }
}
```
