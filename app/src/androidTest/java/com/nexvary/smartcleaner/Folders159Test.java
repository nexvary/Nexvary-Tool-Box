package com.nexvary.smartcleaner;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.TextView;
import java.util.*;
import java.io.*;
import org.junit.*;
import static org.junit.Assert.*;

public class Folders159Test {
    final Flow159Test h=new Flow159Test();
    final StorageGrantTest g=new StorageGrantTest();
    final ContentResolver cr=h.c.getContentResolver();
    final Map<Uri,String> originals=new LinkedHashMap<>();
    final String key=UUID.randomUUID().toString();
    @Before public void start()throws Exception{h.setup();g.change("grant");}
    @After public void end()throws Exception{
        try{
            g.change("grant");
            for(Uri u:originals.keySet())assertEquals(originals.get(u),FileTypeUtils.sha256(h.c,u));
            for(Uri u:originals.keySet())assertTrue(DocumentsContract.deleteDocument(cr,u));
        }finally{try{g.change("revoke");}finally{h.finish();}}
    }
    String add(String suffix,byte[] data)throws Exception{
        String name=suffix+key+".pdf";
        Uri u=DocumentsContract.createDocument(cr,DocumentsContract.buildDocumentUriUsingTree(g.tree,"root"),"application/pdf",name);
        assertNotNull(u);
        try(OutputStream s=cr.openOutputStream(u)){s.write(data);}
        originals.put(u,FileTypeUtils.sha256(h.c,u));return name;
    }
    void pick(Activity a,int button,Uri tree){h.select(a,button,tree,Intent.ACTION_OPEN_DOCUMENT_TREE);}
    void denied(Activity a,int button,TextView result)throws Exception{
        String before=result.getText().toString();
        pick(a,button,null);assertEquals(before,result.getText().toString());
        g.change("revoke");pick(a,button,g.tree);
        h.lab.waitFor("revoked folder",()->a.getString(R.string.open_failed).contentEquals(result.getText()));
        g.change("grant");pick(a,button,g.tree);
    }
    @Test public void duplicates()throws Exception{
        byte[] data=key.getBytes("UTF-8");
        String first=add("a",data),second=add("unknown159-",data);
        String empty=add("zero",new byte[0]),other=add("zero2",new byte[0]);
        data[0]^=1;String different=add("excluded",data);
        DuplicateDocumentFinderActivity a=h.flow.card(DuplicateDocumentFinderActivity.class,"duplicate_document_finder");
        try{
            TextView t=a.findViewById(R.id.duplicateResults);
            denied(a,R.id.pickFolderDuplicates,t);
            h.lab.waitFor("unknown length",()->t.getText().toString().contains(second));
            String report=t.getText().toString();
            for(String name:new String[]{first,second,empty,other})assertTrue(report.contains(name));
            assertFalse(report.contains(different));
        }finally{h.lab.close(a);}
    }
    @Test public void counts()throws Exception{
        FolderOrganizerActivity a=h.flow.card(FolderOrganizerActivity.class,"folder_organizer");
        try{
            TextView t=a.findViewById(R.id.organizerResults);
            denied(a,R.id.pickFolderOrganizer,t);
            h.lab.waitFor("initial counts",()->t.getText().toString().startsWith("Documents: "));
            String initial=t.getText().toString().split("\n")[0];
            int n=Integer.parseInt(initial.substring(11));
            add("one",new byte[]{0,1});add("two",new byte[0]);
            pick(a,R.id.pickFolderOrganizer,g.tree);
            h.lab.waitFor("delta",()->t.getText().toString().startsWith("Documents: "+(n+2)+"\n"));
        }finally{h.lab.close(a);}
    }
}
