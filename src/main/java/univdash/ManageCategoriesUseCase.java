package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC1: dedicated application controller. Owns the validation and workflow for this use case. */
public final class ManageCategoriesUseCase {
    private final TaskRepository repository;
    public ManageCategoriesUseCase(TaskRepository repository) {this.repository=repository;}
    /** Execute UC1; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public Category execute(String id,String name,String color,String tags)throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            name=clean(name,50,"분류 이름");tags=tags.strip();if(tags.length()>150)throw new IllegalArgumentException("태그는 150자 이하입니다.");
            if(!color.matches("#[0-9a-fA-F]{6}"))throw new IllegalArgumentException("색상 형식은 #4768E8입니다.");
            for(Category c:state.categories())if(!c.id().equals(id)&&c.name().equalsIgnoreCase(name))throw new IllegalArgumentException("같은 분류 이름이 있습니다.");
            if(id!=null&&state.categories().stream().noneMatch(c->c.id().equals(id)))throw new IllegalArgumentException("분류가 없습니다.");
            Category value=new Category(id==null?UUID.randomUUID().toString():id,name,color,tags);List<Category> cats=new ArrayList<>(state.categories());
            cats.removeIf(c->c.id().equals(value.id()));cats.add(value);repository.commit(new State(cats,state.tasks()));return value;
        }
    }
}
