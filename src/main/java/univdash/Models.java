package univdash;

import java.time.LocalDate;
import java.util.List;

/** Immutable domain values used by the desktop client and sharing server. */
public final class Models {
    private Models() {}
    /** Priority, from low to high. */
    public enum Priority { LOW, NORMAL, HIGH }
    /** A user-defined course or project. Color is a hexadecimal RGB string. */
    public record Category(String id, String name, String color, String tags) {
        @Override public String toString() { return name; }
    }
    /** An assignment. Empty shareCode means local; a blank ownerToken means a read-only subscriber. */
    public record Task(String id, String title, String categoryId, LocalDate due,
                       Priority priority, boolean completed, long createdAt,
                       String shareCode, String remoteId, String ownerToken, String sourceUrl) {
        public Task {sourceUrl=Links.validate(sourceUrl);}
        public Task(String id,String title,String categoryId,LocalDate due,Priority priority,boolean completed,long createdAt,String shareCode,String remoteId,String ownerToken){this(id,title,categoryId,due,priority,completed,createdAt,shareCode,remoteId,ownerToken,"");}
        public boolean subscriber() { return !shareCode.isEmpty() && ownerToken.isEmpty(); }
        public Task withStatus(boolean value) {
            return new Task(id,title,categoryId,due,priority,value,createdAt,shareCode,remoteId,ownerToken,sourceUrl);
        }
        public Task linked(String code, String remote, String token) {
            return new Task(id,title,categoryId,due,priority,completed,createdAt,code,remote,token,sourceUrl);
        }
    }
    /** A candidate is never persisted until the user reviews and confirms it. */
    public record Candidate(String title, String date, Priority priority, String evidence, String warning,String sourceUrl) {
        public Candidate {sourceUrl=Links.validate(sourceUrl);}
        public Candidate(String title,String date,Priority priority,String evidence,String warning){this(title,date,priority,evidence,warning,"");}
    }
    /** An immutable storage snapshot. */
    public record State(List<Category> categories, List<Task> tasks) {
        public State { categories = List.copyOf(categories); tasks = List.copyOf(tasks); }
    }
    /** Result of an atomic import, including duplicate rows skipped. */
    public record ImportResult(int added, int duplicates) {}
    /** Progress for the current selection. */
    public record Progress(int total, int completed) {
        public int percent() { return total == 0 ? 0 : (int)Math.round(100.0 * completed / total); }
    }
}
