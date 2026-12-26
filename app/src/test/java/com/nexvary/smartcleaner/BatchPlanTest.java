package com.nexvary.smartcleaner;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class BatchPlanTest {
    @Test public void snapshotSkipsOutputsAndDeduplicates(){
        List<String> input=new ArrayList<>(Arrays.asList("a","b","a"));
        BatchPlan<String> plan=new BatchPlan<>(input);
        plan.run(s->{input.add("out"+s);return "out"+s;});
        assertEquals(Arrays.asList("outa","outb"),plan.results);
        assertEquals(2,plan.successful);
        assertTrue(plan.retry.isEmpty());
    }
    @Test public void retryIncludesOnlyFailuresAndUnstartedItems(){
        BatchPlan<Integer> plan=new BatchPlan<>(Arrays.asList(1,2,3,4));
        plan.run(n->{
            if(n==2)throw new java.io.IOException();
            if(n==3)plan.control.cancel();
            return n.toString();
        });
        assertTrue(plan.finished);
        assertEquals(2,plan.successful);
        assertEquals(1,plan.failed);
        assertEquals(3,plan.completed);
        assertEquals(Arrays.asList(2,4),plan.retry);
        BatchPlan<Integer> retry=new BatchPlan<>(plan.retry);
        retry.run(Object::toString);
        assertEquals(Arrays.asList("2","4"),retry.results);
    }
    @Test public void preCancelledPlanDoesNotWrite(){
        BatchPlan<Integer> plan=new BatchPlan<>(Arrays.asList(1,2));
        plan.control.cancel();
        plan.run(n->{throw new AssertionError();});
        assertEquals(plan.inputs,plan.retry);
        assertEquals(0,plan.completed);
    }
}
