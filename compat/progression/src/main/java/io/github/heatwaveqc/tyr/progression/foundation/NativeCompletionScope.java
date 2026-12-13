package io.github.heatwaveqc.tyr.progression.foundation;

import java.util.function.Supplier;

/** One synchronous invocation; multiple accepted native effects coalesce into one receipt.
 * Match only the top frame, so nested casts cannot mark an outer invocation. */
public final class NativeCompletionScope {
    private static final class Frame {
        final Object actor;
        boolean accepted;
        Frame(Object actor){this.actor=actor;}
    }
    private final ThreadLocal<Frame> current=new ThreadLocal<>();
    public <T> T around(Object actor,Supplier<T> operation,Runnable completed){
        Frame prior=current.get(),frame=new Frame(actor);
        current.set(frame);
        try{
            T result=operation.get();
            if(frame.accepted)completed.run();
            return result;
        }finally{if(prior==null)current.remove();else current.set(prior);}
    }
    public void accept(Object actor,boolean accepted){
        Frame frame=current.get();
        if(accepted&&frame!=null&&frame.actor==actor)frame.accepted=true;
    }
}
