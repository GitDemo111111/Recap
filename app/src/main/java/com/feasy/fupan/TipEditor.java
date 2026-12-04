package com.feasy.fupan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.feasy.fupan.db.DiaryDb;
import com.feasy.fupan.model.Tip;

import java.util.Locale;

/** 全屏技巧编辑页：标题 + 占满剩余高度的正文输入。 */
public class TipEditor {
    public interface Listener {
        void onChanged();
    }

    private final Activity act;
    private final FrameLayout host;
    private final DiaryDb db;
    private final View root;
    private final TextView tvTitle;
    private final TextView btnDelete;
    private final EditText etTitle;
    private final EditText etContent;
    private Tip editing;
    private Listener listener;

    public TipEditor(Activity a, FrameLayout host) {
        act = a;
        this.host = host;
        db = DiaryDb.get(a);
        root = LayoutInflater.from(a).inflate(R.layout.editor_tip, null);
        tvTitle = root.findViewById(R.id.tvEditorTitle);
        btnDelete = root.findViewById(R.id.btnDeleteTip);
        etTitle = root.findViewById(R.id.etTipTitle);
        etContent = root.findViewById(R.id.etTipContent);

        root.findViewById(R.id.btnCancelEdit).setOnClickListener(v -> close());
        root.findViewById(R.id.btnSaveTip).setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    public boolean isShowing() {
        return root.getParent() != null;
    }

    public void show(Tip tip, Listener l) {
        editing = tip;
        listener = l;
        tvTitle.setText(tip == null ? "新增技巧" : "编辑技巧");
        btnDelete.setVisibility(tip == null ? View.GONE : View.VISIBLE);
        etTitle.setText(tip == null ? "" : tip.title);
        etContent.setText(tip == null ? "" : tip.content);
        etTitle.setSelection(etTitle.getText().length());

        if (root.getParent() == null) {
            host.addView(root, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
        etTitle.requestFocus();
        root.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etTitle, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 120);
    }

    public void close() {
        InputMethodManager imm = (InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
        }
        if (root.getParent() != null) {
            host.removeView(root);
        }
        editing = null;
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(act, "标题和内容不能都为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (title.isEmpty()) {
            title = content.length() > 12 ? content.substring(0, 12) : content;
        }
        if (editing == null) {
            db.addTip(title, content);
        } else {
            db.updateTip(editing.id, title, content);
        }
        close();
        if (listener != null) {
            listener.onChanged();
        }
    }

    private void confirmDelete() {
        if (editing == null) {
            return;
        }
        final Tip tip = editing;
        new AlertDialog.Builder(act)
                .setTitle("删除技巧")
                .setMessage(tip.title)
                .setPositiveButton("删除", (d, w) -> {
                    db.deleteTip(tip.id);
                    close();
                    if (listener != null) {
                        listener.onChanged();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
