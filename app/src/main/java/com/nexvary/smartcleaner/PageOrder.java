package com.nexvary.smartcleaner;

import java.util.LinkedHashSet;

final class PageOrder {
    private PageOrder(){}
    /** Arabic or ASCII numbers, inclusive ranges in either direction. No ambiguous repeated pages. */
    static int[] parse(String input,int count) {
        if(count<1 || count>10000 || input.length()>50000)throw new IllegalArgumentException();
        LinkedHashSet<Integer> pages=new LinkedHashSet<>();
        String normalized=input.trim().replace('،',',').replace('–','-');
        if(normalized.isEmpty())normalized="1-"+count;
        for(String token:normalized.split(",",-1)){
            String[] pair=token.split("-",-1);
            if(pair.length>2)throw new IllegalArgumentException();
            int start=number(pair[0],count),end=number(pair[pair.length-1],count);
            for(int i=start;;i+=start<end?1:-1){
                if(!pages.add(i-1))throw new IllegalArgumentException();
                if(i==end)break;
            }
        }
        int[] order=new int[pages.size()];
        int pos=0;
        for(int item:pages)order[pos++]=item;
        return order;
    }
    private static int number(String value,int count){
        String text=value.trim();
        if(!text.matches("[0-9٠-٩۰-۹]+")) throw new IllegalArgumentException();
        int n=Integer.parseInt(text);
        if(n<1||n>count)throw new IllegalArgumentException();
        return n;
    }
}
