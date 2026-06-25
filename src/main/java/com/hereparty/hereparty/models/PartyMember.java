package com.hereparty.hereparty.models;

import java.util.UUID;

public class PartyMember {
    private UUID uuid;
    private int partyId;
    private String rank;

    public PartyMember(UUID uuid, int partyId, String rank) {
        this.uuid = uuid;
        this.partyId = partyId;
        this.rank = rank;
    }

    public UUID getUuid() { return uuid; }
    public int getPartyId() { return partyId; }
    public String getRank() { return rank; }
    public void setRank(String rank) { this.rank = rank; }
}
