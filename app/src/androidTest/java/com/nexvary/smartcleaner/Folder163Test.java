package com.nexvary.smartcleaner;

import android.content.ContentResolver;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.OutputStream;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class Folder163Test {
    private static TextView row(LinearLayout pane,String text){
        for(int i=0;i<pane.getChildCount();i++){
            TextView view=(TextView)pane.getChildAt(i);
            if(view.getText().toString().contains(text))return view;
        }
        return null;
    }

    @Test public void childCopyAndReturnPreserveBothFiles() throws Exception {
        JourneyTest lab=new JourneyTest();
        StorageGrantTest grant=new StorageGrantTest();
        lab.setup();
        grant.change("grant");
        ContentResolver cr=lab.c.getContentResolver();
        String uuid=UUID.randomUUID().toString();
        String folder="dir163-"+uuid, file="copy163-"+uuid+".bin";
        Uri root=DocumentsContract.buildDocumentUriUsingTree(grant.tree,"root");
        Uri dir=null,source=null,copy=null;
        DualPaneFileManagerActivity page=null;
        try {
            dir=DocumentsContract.createDocument(cr,root,DocumentsContract.Document.MIME_TYPE_DIR,folder);
            source=DocumentsContract.createDocument(cr,root,"application/octet-stream",file);
            assertNotNull(dir);
            assertNotNull(source);
            try(OutputStream out=cr.openOutputStream(source)){
                out.write(uuid.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            String before=FileTypeUtils.sha256(lab.c,source);
            DualPaneFileManagerActivity a=lab.open(DualPaneFileManagerActivity.class,null);
            page=a;
            lab.test.runOnMainSync(()->{
                a.leftTree=grant.tree;
                a.rightTree=grant.tree;
                a.render();
            });
            lab.waitFor("child",()->row(a.rightList,folder)!=null);
            lab.test.runOnMainSync(()->assertTrue(row(a.rightList,folder).performClick()));
            lab.waitFor("child ready",()->row(a.rightList,a.getString(R.string.create163))!=null&&row(a.leftList,file)!=null);
            lab.test.runOnMainSync(()->{
                assertTrue(row(a.leftList,file).performClick());
                assertTrue(a.findViewById(R.id.copyLeftToRight).performClick());
            });
            lab.waitFor("verified destination",()->row(a.rightList,file)!=null);
            copy=DocumentsContract.buildDocumentUriUsingTree(grant.tree,folder+"/"+file);
            assertEquals(before,FileTypeUtils.sha256(lab.c,copy));
            assertEquals(before,FileTypeUtils.sha256(lab.c,source));
            lab.test.runOnMainSync(()->assertTrue(row(a.rightList,a.getString(R.string.parent163)).performClick()));
            lab.waitFor("parent restored",()->row(a.rightList,folder)!=null);
        } finally {
            if(page!=null)lab.close(page);
            if(copy!=null) DocumentsContract.deleteDocument(cr,copy);
            if(source!=null) DocumentsContract.deleteDocument(cr,source);
            if(dir!=null) DocumentsContract.deleteDocument(cr,dir);
            grant.change("revoke");
            lab.cleanup();
        }
    }
}
