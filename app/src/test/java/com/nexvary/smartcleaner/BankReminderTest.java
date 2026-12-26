package com.nexvary.smartcleaner;

import org.junit.Test;
import static org.junit.Assert.*;

public class BankReminderTest {
    @Test public void independentExpiryAcrossAllChoices(){
        for(int m:new int[]{5,15,30,60}){
            long end=400+m*60000L;
            assertEquals(1000,SafeSessionStore.remaining(400,end-1000,m,4,4));
            assertEquals(0,SafeSessionStore.remaining(400,end,m,4,4));
            assertEquals(0,SafeSessionStore.remaining(400,end+1,m,4,4));
        }
    }
    @Test public void rebootOrUnknownClockCannotExtendReminder(){
        assertEquals(0,SafeSessionStore.remaining(1,5,30,3,4));
        assertEquals(0,SafeSessionStore.remaining(5,1,30,3,3));
        assertEquals(0,SafeSessionStore.remaining(-1,5,30,3,3));
        assertEquals(0,SafeSessionStore.remaining(1,5,30,-1,-1));
        assertEquals(15,SafeSessionStore.duration(Integer.MAX_VALUE));
    }
}
