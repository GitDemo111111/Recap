package com.feasy.fupan.model;

/** 一条经过验证的技巧。 */
public class Tip {
    public long id;
    public String title;
    public String content;
    public long createdAt;
    public long updatedAt;

    public Tip(long id, String title, String content, long createdAt, long updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
