package com.dishii.zelda3;

/** Shared draft selection for category views. No cheat is written until Apply. */
final class CheatSelection {
    static final int SELECTED = 5;
    private final int[] groups, sections, order;
    private long mask;

    CheatSelection(int[] groups, int[] sections, int[] order, long initial) {
        if (groups.length != sections.length || groups.length > 63 || order.length != groups.length)
            throw new IllegalArgumentException("Invalid cheat catalog");
        this.groups=groups.clone();
        this.sections=sections.clone();
        this.order=order.clone();
        for (int i=0; i<groups.length; i++) {
            if ((initial & (1L<<i))!=0) set(i,true);
        }
    }
    long mask() { return mask; }
    boolean checked(int i) { return (mask & (1L<<i))!=0; }
    int count() { return Long.bitCount(mask); }
    int count(int section) {
        if (section==SELECTED) return count();
        int n=0;
        for(int i=0;i<sections.length;i++) if(sections[i]==section && checked(i)) n++;
        return n;
    }
    void set(int index, boolean on) {
        if (!on) { mask &= ~(1L<<index); return; }
        int group=groups[index];
        if(group!=0) for(int i=0;i<groups.length;i++)
            if(i!=index && groups[i]==group) mask &= ~(1L<<i);
        mask |= 1L<<index;
    }
    int[] visible(int section) {
        int n=0;
        for(int i:order) if(section==SELECTED ? checked(i) : sections[i]==section) n++;
        int[] result=new int[n]; n=0;
        for(int i:order) if(section==SELECTED ? checked(i) : sections[i]==section) result[n++]=i;
        return result;
    }
}
