package com.nexvary.smartcleaner;

/** Adaptive local threshold using rolling column sums, with no full-page integral array. */
final class PaperFilter {
    static int gray(int pixel){
        int value=(77*((pixel>>>16)&255)+150*((pixel>>>8)&255)+29*(pixel&255))>>>8;
        return 255-(255-value)*(pixel>>>24)/255;
    }
    static void apply(int[] pixels,int width,int height,boolean binary) throws java.io.InterruptedIOException{
        if(width<=0||height<=0||(long)width*height!=pixels.length)throw new IllegalArgumentException();
        int r=Math.min(48,Math.max(3,Math.min(width,height)/50));
        int[] sums=new int[width];
        byte[] luminance=new byte[pixels.length];
        for(int i=0;i<pixels.length;i++)luminance[i]=(byte)gray(pixels[i]);
        for(int y=0;y<height;y++){
            if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException();
            int top=Math.max(0,y-r),bottom=Math.min(height-1,y+r);
            for(int x=0;x<width;x++){
                if(y==0)for(int k=0;k<=bottom;k++)sums[x]+=luminance[k*width+x]&255;
                else{
                    if(y>r)sums[x]-=luminance[(top-1)*width+x]&255;
                    if(y+r<height)sums[x]+=luminance[bottom*width+x]&255;
                }
            }
            int total=0;
            for(int x=0;x<width;x++){
                if(x==0)for(int k=0;k<=Math.min(r,width-1);k++)total+=sums[k];
                else{
                    if(x>r)total-=sums[x-r-1];
                    if(x+r<width)total+=sums[x+r];
                }
                int mean=total/((bottom-top+1)*(Math.min(width-1,x+r)-Math.max(0,x-r)+1));
                int i=y*width+x, value=luminance[i]&255;
                int adjusted=binary?(value<Math.max(42,mean-12)?0:255):
                        Math.max(0,Math.min(255,value*245/Math.max(80,mean)));
                pixels[i]=0xff000000|adjusted*0x010101;
            }
        }
    }
}
