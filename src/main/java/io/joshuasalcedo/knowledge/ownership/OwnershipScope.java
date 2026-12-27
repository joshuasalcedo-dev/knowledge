package io.joshuasalcedo.knowledge.ownership;

import io.joshuasalcedo.knowledge.internal.Checks;
import io.joshuasalcedo.knowledge.KnowledgeException;
import io.joshuasalcedo.knowledge.KnowledgeException.Reason;

/**
 * Whose something is: everybody's ({@link Everybody}), or one owner's ({@link Owned}).
 *
 * <p>Everybody can use what is everybody's, but nobody changes it as an owner. What one owner has is seen and changed
 * by that owner alone.
 */
public sealed interface OwnershipScope {

    /**
     * Everybody's.
     *
     * @return the scope
     */
    static OwnershipScope system() {
        return new Everybody();
    }

    /**
     * One owner's.
     *
     * @param owner the owner
     * @return the scope
     */
    static OwnershipScope of(OwnerId owner) {
        return new Owned(owner);
    }

    /**
     * Returns whether this is everybody's.
     *
     * @return whether it is
     */
    default boolean isSystem() {
        return this instanceof Everybody;
    }

    /**
     * Returns whether an owner may see and use this.
     *
     * @param owner who asks
     * @return whether it is everybody's, or that owner's
     */
    default boolean isVisibleTo(OwnerId owner) {
        return isSystem() || equals(of(owner));
    }

    /**
     * Returns whether something with this scope may point to something with another one.
     *
     * <p>An owner may build on what is everybody's. The other way round, one owner would decide for all others.
     *
     * @param other the scope of what it points to
     * @return whether it may
     */
    default boolean mayPointTo(OwnershipScope other) {
        return other.isSystem() || equals(other);
    }

    /**
     * Refuses a change by anybody but the owner. What is everybody's is refused too.
     *
     * @param owner who wants to change something
     * @throws KnowledgeException if it is not that owner's
     */
    default void requireOwner(OwnerId owner) {
        if (!equals(of(owner))) {
            throw new KnowledgeException(Reason.NOT_OWNER, owner + " may not change what is " + this);
        }
    }

    /** Everybody's. */
    record Everybody() implements OwnershipScope {

        /** Creates the scope. */
        public Everybody {
        }

        /**
         * Says whose it is.
         *
         * @return the words
         */
        @Override
        public String toString() {
            return "everybody's";
        }
    }

    /**
     * One owner's.
     *
     * @param owner the owner
     */
    record Owned(OwnerId owner) implements OwnershipScope {

        /**
         * Checks the owner.
         *
         * @param owner the owner
         */
        public Owned {
            Checks.present(owner, "owner");
        }

        /**
         * Says whose it is.
         *
         * @return the words
         */
        @Override
        public String toString() {
            return owner + "'s";
        }
    }
}
