package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC4: pure priority ordering controller. Does not mutate or persist its input. */
public final class ViewPriorityUseCase {
    /** Incomplete first; deadline ascending, missing deadline last, priority descending, creation order. */
    public List<Task> execute(List<Task> tasks){return tasks.stream().sorted(Comparator.comparing(Task::completed)
            .thenComparing(Task::due,Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Task::priority,Comparator.reverseOrder()).thenComparingLong(Task::createdAt).thenComparing(Task::id)).toList();}
}
