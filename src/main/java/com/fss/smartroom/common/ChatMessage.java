package com.fss.smartroom.common;

import java.io.Serializable;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Objet echange sur la socket TCP du chat (ObjectOutputStream / ObjectInputStream). */
public class ChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Kind { HELLO, PUBLIC, PRIVATE, USERS, SYSTEM, BYE }

    private final Kind kind;
    private final String from;
    private final String to;
    private final String content;
    private final LocalTime time;
    private final ArrayList<String> users;

    public ChatMessage(Kind kind, String from, String to, String content) {
        this(kind, from, to, content, null);
    }

    public ChatMessage(Kind kind, String from, String to, String content, List<String> users) {
        this.kind = kind;
        this.from = from;
        this.to = to;
        this.content = content;
        this.time = LocalTime.now().withNano(0);
        this.users = users == null ? null : new ArrayList<>(users);
    }

    public Kind getKind() { return kind; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getContent() { return content; }
    public LocalTime getTime() { return time; }
    public List<String> getUsers() { return users; }
}
