package com.hereparty.hereparty.models;

import java.util.ArrayList;
import java.util.List;

public class Party {
    private int id;
    private String name;
    private int level;
    private int xp;
    private List<PartyMember> members;

    public Party(int id, String name, int level, int xp) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.xp = xp;
        this.members = new ArrayList<>();
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getLevel() { return level; }
    public int getXp() { return xp; }
    public List<PartyMember> getMembers() { return members; }

    public void addMember(PartyMember member) {
        this.members.add(member);
    }
}
