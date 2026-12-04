package com.feasy.fupan;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.model.Tip;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TipsPanel {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Activity act;
    private final FrameLayout host;
    private final View root;
    private final ListView list;
    private final TextView empty;
    private final DiaryDb db;
    private final TipEditor editor;
    private List<Tip> data = new ArrayList<>();
    private final TipsAdapter adapter;

    public TipsPanel(Activity a, FrameLayout overlayHost) {
        act = a;
        host = overlayHost;
        db = DiaryDb.get(a);
        root = LayoutInflater.from(a).inflate(R.layout.panel_tips, null);
        list = root.findViewById(R.id.tipList);
        empty = root.findViewById(R.id.tvTipsEmpty);
        editor = new TipEditor(a, overlayHost);

        root.findViewById(R.id.btnCloseTips).setOnClickListener(v -> hide());
        root.findViewById(R.id.btnAddTip).setOnClickListener(v -> editor.show(null, this::refresh));

        adapter = new TipsAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < data.size()) {
                editor.show(data.get(position), this::refresh);
            }
        });
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < data.size()) {
                confirmDelete(data.get(position));
            }
            return true;
        });
    }

    public boolean isShowing() {
        return host.getChildCount() > 0 && root.getParent() != null;
    }

    public boolean isEditing() {
        return editor.isShowing();
    }

    public void closeEditor() {
        editor.close();
    }

    public void show() {
        if (root.getParent() == null) {
            host.addView(root, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            // 让技巧面板位于编辑页下方
            root.bringToFront();
        }
        refresh();
    }

    public void hide() {
        editor.close();
        if (root.getParent() != null) {
            host.removeView(root);
        }
    }

    public void refresh() {
        data = db.tips();
        adapter.notifyDataSetChanged();
        empty.setVisibility(data.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(final Tip t) {
        new AlertDialog.Builder(act)
                .setTitle("删除技巧")
                .setMessage(t.title)
                .setPositiveButton("删除", (d, w) -> {
                    db.deleteTip(t.id);
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private class TipsAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return data.size();
        }

        @Override
        public Object getItem(int position) {
            return data.get(position);
        }

        @Override
        public long getItemId(int position) {
            return data.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = LayoutInflater.from(act).inflate(R.layout.item_tip, parent, false);
            }
            Tip t = data.get(position);
            TextView title = v.findViewById(R.id.tvTipTitle);
            TextView content = v.findViewById(R.id.tvTipContent);
            TextView time = v.findViewById(R.id.tvTipTime);
            title.setText(t.title);
            content.setText(t.content.isEmpty() ? "（没有正文）" : t.content);
            time.setText("更新于 " + LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(t.updatedAt), ZoneId.systemDefault()).format(FMT));
            return v;
        }
    }
}
