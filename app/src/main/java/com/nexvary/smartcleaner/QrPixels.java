package com.nexvary.smartcleaner;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Collections;

final class QrPixels {
    static int[] encode(String text,int size)throws WriterException {
        BitMatrix m=new QRCodeWriter().encode(text,BarcodeFormat.QR_CODE,size,size,
                Collections.singletonMap(EncodeHintType.CHARACTER_SET,"UTF-8"));
        int[] pixels=new int[size*size];
        for(int y=0;y<size;y++)for(int x=0;x<size;x++)
            pixels[y*size+x]=m.get(x,y)?0xff000000:0xffffffff;
        return pixels;
    }
    static Result read(int[] pixels,int width,int height)throws NotFoundException{
        RGBLuminanceSource src=new RGBLuminanceSource(width,height,pixels);
        return new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(src)));
    }
}
