package io.github.heatwaveqc.tyr.progression;
import io.github.heatwaveqc.tyr.progression.foundation.NativeCompletionScope;
import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class NativeCompletionScopeTest {
    @Test void acceptedSpawnsCoalesceAndRequireExactActor(){
        var scope=new NativeCompletionScope();var count=new AtomicInteger();var p=new Object();
        scope.accept(p,true);
        scope.around(p,()->{scope.accept(new Object(),true);scope.accept(p,false);return false;},count::incrementAndGet);
        assertEquals(0,count.get());
        assertFalse(scope.around(p,()->{scope.accept(p,true);scope.accept(p,true);return false;},count::incrementAndGet));
        assertEquals(1,count.get());
    }
    @Test void nestedAndExceptionalScopesDoNotLeak(){
        var scope=new NativeCompletionScope();var count=new AtomicInteger();var p=new Object();var other=new Object();
        scope.around(p,()->{
            scope.around(other,()->{scope.accept(p,true);scope.accept(other,true);return 1;},count::incrementAndGet);
            return 2;
        },count::incrementAndGet);
        assertEquals(1,count.get());
        assertThrows(IllegalStateException.class,()->scope.around(p,()->{scope.accept(p,true);throw new IllegalStateException();},count::incrementAndGet));
        scope.around(p,()->0,count::incrementAndGet);
        assertEquals(1,count.get());
    }
}
