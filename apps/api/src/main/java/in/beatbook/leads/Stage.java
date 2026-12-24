package in.beatbook.leads;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

enum Stage {
    NEW,
    CONTACTED,
    QUOTED,
    WON,
    LOST;

    static final Set<Stage> OPEN = EnumSet.of(NEW, CONTACTED, QUOTED);

    /**
     * Open leads move freely, because reps do skip steps and make mistakes.
     * Winning needs a quote first and is final. A lost lead can be picked up again.
     */
    boolean canMoveTo(Stage next) {
        return switch (this) {
            case NEW, CONTACTED -> next != this && next != WON;
            case QUOTED -> next != this;
            case WON -> false;
            case LOST -> next == CONTACTED;
        };
    }

    List<Stage> nextStages() {
        return Arrays.stream(values()).filter(this::canMoveTo).toList();
    }
}
