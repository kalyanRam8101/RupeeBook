package com.kalyan.rupeebook;
public final class ParserSmoke {
  static Parser.Entry check(String sender,String sms,String kind,String suffix,long paise) {
    Parser.Entry e=Parser.parse(sender,sms);
    if(e==null||!e.kind.equals(kind)||!e.last4.equals(suffix)||e.paise!=paise)throw new AssertionError(kind+": "+(e==null?"null":e.kind+"/"+e.last4+"/"+e.paise));
    return e;
  }
  public static void main(String[] args) {
    long total=0;
    for(int n:new int[]{50,30,20}) total+=check("VM-AXISBK-T","INR "+n+".00 spent on Axis Bank Credit Card no. XX4535 at TEST SHOP. Avl limit INR 9000.00","Purchase","4535",n*100).paise;
    if(total!=10000)throw new AssertionError("total");
    check("AX-AXISBK","INR 100.02 debited from A/c no. XX1234 via UPI.","UPI debit","1234",10002);
    check("AX-AXISFT","FASTag XX1234 debited INR 55.00 at TEST Toll.","Toll","1234",5500);
    check("AX-AXISFT","FASTag XX1234 recharge of Rs. 500 was successful.","FASTag top-up","1234",50000);
    check("VM-SBICRD","Payment of INR 1250.00 received for SBI Card ending 9012.","Card repayment","9012",125000);
    Parser.Entry due=check("VM-SBICRD","Statement for SBI Card ending 9012. Minimum Amount Due Rs. 100. Total Amount Due Rs. 1,250.00. Payment due date: 20/12/2026.","Statement due","9012",125000);
    if(!"2026-12-20".equals(due.due))throw new AssertionError(due.due);
    Parser.Entry auto=check("AX-AXISBK","Autopay INR 250.00 will be debited from account XX1234 scheduled for 20-Dec-2026.","Upcoming autopay","1234",25000);
    if(!"2026-12-20".equals(auto.due))throw new AssertionError(auto.due);
    check("AX-AXISBK","INR 100 debited from A/c XX1234 for transfer to self.","Transfer","1234",10000);
    check("AX-AXISBK","Refund of INR 50 to Credit Card XX4535.","Refund","4535",5000);
    if(Parser.parse("AXISBK","OTP 123456 for INR 500 spent on Credit Card XX4535.")!=null)throw new AssertionError("OTP");
    if(Parser.parse("AXISBK","Transaction failed. INR 50 debited from A/c XX1234.")!=null)throw new AssertionError("failed");
    if(Parser.parse("+919999999999","INR 50 spent on Credit Card XX4535.")!=null)throw new AssertionError("sender");
    System.out.println("14 synthetic message cases and the ₹100 card total passed");
  }
}
