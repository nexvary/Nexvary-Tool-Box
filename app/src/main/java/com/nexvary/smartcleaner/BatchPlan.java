package com.nexvary.smartcleaner;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;

/** Fixed membership and per-item publication boundaries prevent recursive output processing. */
final class BatchPlan<T> {
    interface Operation<T> { String process(T input) throws Exception; }
    final List<T> inputs;
    final List<T> retry=new ArrayList<>();
    final List<String> results=new ArrayList<>();
    final ScanControl control=new ScanControl();
    volatile int completed;
    volatile boolean finished;
    int successful,failed;

    BatchPlan(Collection<T> selected) {
        inputs=java.util.Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(selected)));
        if(inputs.isEmpty() || inputs.contains(null)) throw new IllegalArgumentException();
    }

    void run(Operation<T> operation){
        try{
            for(T item:inputs){
                // Cancel at a safe boundary. Never interrupt a provider halfway through rename.
                if(control.stopped())break;
                try{
                    String result=operation.process(item);
                    if(result==null)throw new java.io.IOException();
                    results.add(result);
                    successful++;
                }catch(Exception error){
                    results.add(null);
                    retry.add(item);
                    failed++;
                }
                completed++;
            }
        }finally{
            retry.addAll(inputs.subList(completed,inputs.size()));
            finished=true;
        }
    }
}
