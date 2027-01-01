package com.dishii.zelda3;

import java.util.Arrays;

public final class CheatSelectionTest {
    public static void main(String[] args) {
        int[] groups = new int[43], sections = new int[43], order = new int[43];
        for(int i=0;i<43;i++){order[i]=i;sections[i]=i/10;}
        groups[1]=groups[11]=1;
        groups[38]=groups[42]=2;
        CheatSelection selection=new CheatSelection(groups,sections,order,(1L<<42)|(1L<<1));
        assert selection.count()==2;
        assert selection.count(4)==1;
        assert Arrays.equals(selection.visible(CheatSelection.SELECTED),new int[]{1,42});
        selection.set(11,true);
        assert !selection.checked(1) && selection.checked(11);
        assert selection.count(0)==0 && selection.count(1)==1;
        selection.set(38,true);
        assert !selection.checked(42) && selection.checked(38);
        assert selection.mask()==((1L<<38)|(1L<<11));
        selection.set(11,false);
        assert Arrays.equals(selection.visible(CheatSelection.SELECTED),new int[]{38});
        selection.set(38,false);
        assert selection.mask()==0 && selection.visible(CheatSelection.SELECTED).length==0;
        assert selection.visible(4).length==3;
        long initial=(1L<<1)|(1L<<11)|(1L<<42)|(1L<<63);
        selection=new CheatSelection(groups,sections,order,initial);
        assert selection.mask()==((1L<<11)|(1L<<42));
        System.out.println("Cheat picker draft: category filtering, conflict groups, selected view and high bits passed.");
    }
}
