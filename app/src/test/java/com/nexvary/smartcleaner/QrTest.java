package com.nexvary.smartcleaner;
import static org.junit.Assert.*;
import org.junit.Test;

public class QrTest {
 @Test public void arabicPayload()throws Exception{
    String value="بحث.pdf • نَصّ عربي 123 / English";
    assertEquals(value,QrPixels.read(QrPixels.encode(value,480),480,480).getText());
 }
 @Test public void blankImage(){
    assertThrows(com.google.zxing.NotFoundException.class,()->QrPixels.read(new int[256*256],256,256));
 }
}
