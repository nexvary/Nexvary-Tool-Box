package com.nexvary.smartcleaner;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.ImageButton;

import java.util.List;

public class FileAdapter extends BaseAdapter {
    private final List<MediaItem> items;
    private final LayoutInflater inflater;
    public FileAdapter(Context context, List<MediaItem> items) { this.items = items; this.inflater = LayoutInflater.from(context); }
    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return position; }
    @Override public View getView(int position, View convertView, ViewGroup parent) {
        Holder h;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_file, parent, false);
            h = new Holder(); h.check = convertView.findViewById(R.id.check); h.name = convertView.findViewById(R.id.name); h.meta = convertView.findViewById(R.id.meta); h.open = convertView.findViewById(R.id.openFile); convertView.setTag(h);
        } else h = (Holder) convertView.getTag();
        MediaItem item = items.get(position);
        h.check.setOnCheckedChangeListener(null);
        h.check.setChecked(item.selected);
        h.check.setOnCheckedChangeListener((buttonView, isChecked) -> item.selected = isChecked);
        boolean excluded = ExclusionStore.isExcluded(convertView.getContext(), item);
        Context ctx=convertView.getContext();
        h.check.setEnabled(!excluded);
        h.check.setContentDescription(item.name);
        h.name.setText(excluded?ctx.getString(R.string.protected157,item.name):item.name);
        String summary=ctx.getString(R.string.pair157,FormatUtils.bytes(item.size),FormatUtils.date(item.modified));
        h.meta.setText(item.relativePath.isEmpty()?summary:ctx.getString(R.string.pair157,summary,android.text.BidiFormatter.getInstance().unicodeWrap(item.relativePath)));
        h.open.setOnClickListener(v -> UniversalFileRouter.open((android.app.Activity) v.getContext(), item.uri));
        convertView.setOnClickListener(v -> { if (!ExclusionStore.isExcluded(v.getContext(), item)) item.selected = !item.selected; notifyDataSetChanged(); });
        return convertView;
    }
    private static class Holder { CheckBox check; TextView name, meta; ImageButton open; }
}
