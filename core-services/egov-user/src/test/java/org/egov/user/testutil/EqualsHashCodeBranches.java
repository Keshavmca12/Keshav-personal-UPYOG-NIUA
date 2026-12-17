package org.egov.user.testutil;

import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Exercises Lombok-generated equals/hashCode branches (null fields, unequal values, type checks).
 */
public final class EqualsHashCodeBranches {

    private EqualsHashCodeBranches() {}

    public static <T> void exercise(T left, Supplier<T> equalSupplier) {
        exercise(left, equalSupplier, new Consumer[0]);
    }

    @SafeVarargs
    public static <T> void exercise(T left, Supplier<T> equalSupplier, Consumer<T>... makeUnequal) {
        T equalCopy = equalSupplier.get();
        assertEquals(left, left);
        assertNotEquals(null, left);
        assertNotEquals(left, "unrelated-type");
        assertEquals(left, equalCopy);
        assertEquals(left.hashCode(), equalCopy.hashCode());
        for (Consumer<T> mutation : makeUnequal) {
            T other = equalSupplier.get();
            mutation.accept(other);
            assertNotEquals(left, other);
        }
    }

    /** Covers Lombok equals null/non-null branches in both directions for one field. */
    public static <T> void mutualNullFieldInequality(Supplier<T> factory, Consumer<T> clearField) {
        T full = factory.get();
        T cleared = factory.get();
        clearField.accept(cleared);
        assertNotEquals(full, cleared);
        assertNotEquals(cleared, full);
    }
}