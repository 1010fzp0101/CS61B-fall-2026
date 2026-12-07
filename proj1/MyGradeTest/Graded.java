import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Points for one all-or-nothing grade test. {@code flag} is set only for Project 1A. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Graded {
    int points();

    String flag() default "";
}
