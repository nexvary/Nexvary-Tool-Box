package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.RecoverableSecurityException;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentSender;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.DocumentsContract;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class DetailsActivity extends BaseActivity {
    private static final int REQ_DELETE = 2201;
    private final ArrayList<MediaItem> items = new ArrayList<>();
    private FileAdapter adapter;
    private TextView infoText;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);
        String type = getIntent().getStringExtra("type");
        String title = getIntent().getStringExtra("title");
        if (type == null) type = "all";
        items.addAll(ScanStore.latest.byType(type));

        ((TextView) findViewById(R.id.titleText)).setText(title == null ? getString(R.string.app_name) : title);
        infoText = findViewById(R.id.infoText);
        ListView list = findViewById(R.id.listView);
        adapter = new FileAdapter(this, items); list.setAdapter(adapter);
        list.setOnItemLongClickListener((parent, view, position, id) -> { MediaItem item = items.get(position); ExclusionStore.toggle(this, item); item.selected = false; adapter.notifyDataSetChanged(); Toast.makeText(this, ExclusionStore.isExcluded(this,item) ? R.string.excluded_on : R.string.excluded_off, Toast.LENGTH_SHORT).show(); return true; });
        updateInfo();

        ((Button)findViewById(R.id.selectAllButton)).setOnClickListener(v -> { for (MediaItem i : items) i.selected = !ExclusionStore.isExcluded(this, i); adapter.notifyDataSetChanged(); updateInfo(); });
        ((Button)findViewById(R.id.deleteButton)).setOnClickListener(v -> confirmDelete());
    }


    private void updateInfo() {
        if (items.isEmpty()) infoText.setText(R.string.no_items);
        else {
            long total = 0; for (MediaItem i : items) total += i.size;
            infoText.setText(getString(R.string.delete_prompt,items.size(),FormatUtils.bytes(total),getString(R.string.safe_delete)));
        }
    }

    private void confirmDelete() {
        ArrayList<MediaItem> selected = new ArrayList<>();
        for (MediaItem i : items) if (i.selected && !ExclusionStore.isExcluded(this, i)) selected.add(i);
        if (selected.isEmpty()) { Toast.makeText(this, R.string.no_items, Toast.LENGTH_SHORT).show(); return; }
        long bytes = 0; for (MediaItem i : selected) bytes += i.size;
        final long totalBytes = bytes;
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_selected)
                .setMessage(getString(R.string.delete_prompt,selected.size(),FormatUtils.bytes(totalBytes),getString(R.string.safe_delete)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_selected, (d, w) -> requestSystemDelete(selected))
                .show();
    }

    private void requestSystemDelete(ArrayList<MediaItem> selected) {
        ArrayList<Uri> mediaUris = new ArrayList<>();
        ArrayList<MediaItem> deleted=new ArrayList<>();
        ArrayList<MediaItem> media=new ArrayList<>();
        for(MediaItem item:selected){
            if(DocumentsContract.isDocumentUri(this,item.uri)){
                try{
                    if(DocumentsContract.deleteDocument(getContentResolver(),item.uri))deleted.add(item);
                }catch(Exception ignored){ /* Leave this row available for retry. */ }
            }else{
                media.add(item);
                mediaUris.add(item.uri);
            }
        }
        if(!media.isEmpty()&&Build.VERSION.SDK_INT>=30){
            try{
                PendingIntent pi=MediaStore.createDeleteRequest(getContentResolver(),mediaUris);
                pending.clear();
                pending.addAll(media);
                startIntentSenderForResult(pi.getIntentSender(),REQ_DELETE,null,0,0,0);
            }catch(Exception e){
                pending.clear();
                Toast.makeText(this,R.string.could_not_delete_file,Toast.LENGTH_SHORT).show();
            }
            if(selected.size()!=media.size())refreshDeleted(deleted,selected.size()-media.size());
            return;
        }
        for(MediaItem item:media){
            try{
                if(getContentResolver().delete(item.uri,null,null)>0)deleted.add(item);
            }catch(RecoverableSecurityException e){
                if(pending.isEmpty()){
                    try{
                        pending.add(item);
                        startIntentSenderForResult(e.getUserAction().getActionIntent().getIntentSender(),REQ_DELETE,null,0,0,0);
                    }catch(IntentSender.SendIntentException ignored){pending.clear();}
                }
            }catch(Exception ignored){ /* Failed items remain selected. */ }
        }
        if(selected.size()>pending.size())refreshDeleted(deleted,selected.size()-pending.size());
    }

    private final ArrayList<MediaItem> pending=new ArrayList<>();
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=REQ_DELETE)return;
        ArrayList<MediaItem> requested=new ArrayList<>(pending);
        pending.clear();
        if(result!=RESULT_OK||requested.isEmpty())return;
        if(Build.VERSION.SDK_INT>=30)refreshDeleted(requested,requested.size());
        else requestSystemDelete(requested);
    }
    private void refreshDeleted(ArrayList<MediaItem> deleted,int count){
        ScanStore.removeItems(deleted);
        items.removeAll(deleted);
        adapter.notifyDataSetChanged();
        updateInfo();
        Toast.makeText(this,getString(R.string.file_count,deleted.size(),count),Toast.LENGTH_SHORT).show();
    }
}
