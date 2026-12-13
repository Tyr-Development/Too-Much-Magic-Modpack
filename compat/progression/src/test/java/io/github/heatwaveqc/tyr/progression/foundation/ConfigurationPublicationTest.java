package io.github.heatwaveqc.tyr.progression.foundation;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import static org.junit.jupiter.api.Assertions.*;

class ConfigurationPublicationTest {
    private record Generation(Map<String,String> paths,Map<String,String> gates,Map<String,String> resources){
        Generation{paths=Map.copyOf(paths);gates=Map.copyOf(gates);resources=Map.copyOf(resources);}
    }
    private static Generation generation(String marker){
        return new Generation(Map.of("path",marker),Map.of("gate",marker),Map.of("resource",marker));
    }
    @Test void rejectedPreparationLeavesWholePreviousGeneration(){
        var old=generation("old");var publication=new ConfigurationPublication<>(old);
        assertThrows(IllegalArgumentException.class,()->publication.replace(()->{
            var paths=new HashMap<>(old.paths());paths.put("path","new");
            throw new IllegalArgumentException("late enrollment failure");
        }));
        assertSame(old,publication.current());
        assertThrows(NullPointerException.class,()->publication.replace(()->null));
        assertSame(old,publication.current());
    }
    @Test void acceptedReplacementAndCapturedGenerationRemainCoherent(){
        var publication=new ConfigurationPublication<>(generation("old"));var captured=publication.current();
        var next=publication.replace(()->generation("new"));
        assertSame(next,publication.current());
        assertEquals(List.of("new","new","new"),List.of(next.paths().get("path"),next.gates().get("gate"),next.resources().get("resource")));
        assertEquals(List.of("old","old","old"),List.of(captured.paths().get("path"),captured.gates().get("gate"),captured.resources().get("resource")));
    }
    @Test void defensiveCopyAndResetDoNotLeakOldMetadata(){
        var paths=new HashMap<String,String>();paths.put("path","old");
        var initial=new Generation(paths,Map.of("gate","old"),Map.of("resource","old"));
        var publication=new ConfigurationPublication<>(initial);
        paths.clear();assertEquals("old",publication.current().paths().get("path"));
        publication.publish(new Generation(Map.of(),Map.of(),Map.of()));
        assertTrue(publication.current().paths().isEmpty());assertTrue(publication.current().gates().isEmpty());assertTrue(publication.current().resources().isEmpty());
        assertEquals("old",initial.paths().get("path"));
    }
}
