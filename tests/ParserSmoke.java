package com.kalyan.rupeebook;

public final class ParserSmoke {
  static int cases;

  static Parser.Entry expect(String name,String sender,String message,String bank,String instrument,String last4,String kind,long paise,String due) {
    Parser.Entry e=Parser.parse(sender,message);
    if(e==null||!e.bank.equals(bank)||!e.instrument.equals(instrument)||!e.last4.equals(last4)||!e.kind.equals(kind)||e.paise!=paise||!e.due.equals(due))
      throw new AssertionError(name+": expected "+bank+"/"+instrument+"/"+last4+"/"+kind+"/"+paise+"/"+due+", got "+(e==null?"null":e.bank+"/"+e.instrument+"/"+e.last4+"/"+e.kind+"/"+e.paise+"/"+e.due));
    cases++;
    return e;
  }

  static Parser.Entry expectBank(String name,String bank,String message,String instrument,String last4,String kind,long paise) {
    Parser.Entry e=Parser.parseBank(bank,message);
    if(e==null||!e.bank.equals(bank)||!e.instrument.equals(instrument)||!e.last4.equals(last4)||!e.kind.equals(kind)||e.paise!=paise)
      throw new AssertionError(name+": notification parse mismatch: "+(e==null?"null":e.bank+"/"+e.instrument+"/"+e.last4+"/"+e.kind+"/"+e.paise));
    cases++;
    return e;
  }

  static void reject(String name,String sender,String message) {
    if(Parser.parse(sender,message)!=null)throw new AssertionError(name+": unexpectedly parsed");
    cases++;
  }

  static void rejectBank(String name,String bank,String message) {
    if(Parser.parseBank(bank,message)!=null)throw new AssertionError(name+": unexpectedly parsed");
    cases++;
  }

  public static void main(String[] args) {
    expect("Axis credit-card purchase","AX-AXISBK","INR 50.00 spent on Axis Bank Credit Card no. XX4535 at TEST SHOP.","Axis Bank","Credit card","4535","Purchase",5000,"");
    expect("Axis UPI debit","VM-AXISBK-T","INR 100.02 debited from A/c no. XX1234 via UPI.","Axis Bank","Account","1234","UPI debit",10002,"");
    expect("Axis account cash withdrawal","AX-AXISBK","Rs. 500 withdrawn from account ending 7788.","Axis Bank","Account","7788","Debit",50000,"");
    expect("Axis debit-card purchase","AX-AXISBK","INR 75.00 used on Debit Card XX1111 at TEST SHOP.","Axis Bank","Debit card","1111","Debit",7500,"");
    expect("Incoming credit: credited","AX-AXISBK","INR 1,250.00 credited to your Axis Bank account XX1234 from ALICE via UPI.","Axis Bank","Account","1234","Credit",125000,"");
    expect("Incoming credit: received from person","VM-AXISBK-T","You received INR 750.00 from ALICE in your Axis account XX1234.","Axis Bank","Account","1234","Credit",75000,"");
    expect("Incoming credit: money sent to you","AX-AXISBK","INR 250.00 was money sent to you by ALICE.","Axis Bank","","","Credit",25000,"");
    expect("Incoming credit: transfer from account","AX-AXISBK","INR 300.00 transferred from A/c XX1234 by ALICE.","Axis Bank","Account","1234","Credit",30000,"");
    expect("Incoming credit: cash deposit","AX-AXISBK","INR 500.00 deposited in A/c XX1234.","Axis Bank","Account","1234","Credit",50000,"");
    expect("Card refund","AX-AXISCC","Refund of INR 50.00 to Credit Card XX4535.","Axis Bank","Credit card","4535","Refund",5000,"");
    expect("Own-account transfer","AX-AXISBK","INR 100 debited from A/c XX1234 for transfer to self.","Axis Bank","Account","1234","Transfer",10000,"");
    expect("Scheduled autopay","AX-AXISBK","Autopay INR 250.00 will be debited from account XX1234 scheduled for 20-Dec-2026.","Axis Bank","Account","1234","Upcoming autopay",25000,"2026-12-20");
    expect("FASTag toll","AX-AXISFT","FASTag XX1234 debited INR 55.00 at TEST Toll.","Axis Bank","FASTag","1234","Toll",5500,"");
    expect("FASTag top-up","AX-AXISFT","FASTag XX1234 recharge of Rs. 500 was successful.","Axis Bank","FASTag","1234","FASTag top-up",50000,"");
    expect("SBI credit-card purchase","VM-SBICRD","INR 350.00 spent on SBI Card ending 9012 at TEST SHOP.","SBI Card","Credit card","9012","Purchase",35000,"");
    expect("SBI card repayment","VM-SBICRD","Payment of INR 1,250.00 received for SBI Card ending 9012.","SBI Card","Credit card","9012","Card repayment",125000,"");
    expect("SBI statement due","VM-SBICRD","Statement for SBI Card ending 9012. Minimum Amount Due Rs. 100. Total Amount Due Rs. 1,250.00. Payment due date: 20/12/2026.","SBI Card","Credit card","9012","Statement due",125000,"2026-12-20");
    expect("SBI amount payable","SBICRD","Statement for SBI Card ending 9012. Amount Payable: Rs. 2,400.00. Due date 20-Dec-2026.","SBI Card","Credit card","9012","Statement due",240000,"2026-12-20");
    expect("SBI reward credit","SBICRD","INR 125.00 credited to SBI Card rewards account.","SBI Card","Credit card","","Credit",12500,"");
    expect("Axis rupee symbol","AX-AXISBK","₹450 debited from A/c XX1122.","Axis Bank","Account","1122","Debit",45000,"");
    expect("Axis comma-separated amount","AX-AXISBK","Rs. 12,345.67 spent on Credit Card XX4535 at TEST SHOP.","Axis Bank","Credit card","4535","Purchase",1234567,"");
    expect("Axis available balance excluded","AX-AXISBK","INR 42.00 debited from A/c XX1234. Avl bal INR 800.00.","Axis Bank","Account","1234","Debit",4200,"");
    expect("Axis sender variant","VM-AXISUP-T","INR 90.00 credited to A/c XX1234.","Axis Bank","Account","1234","Credit",9000,"");
    expectBank("Axis app notification format","Axis Bank","Axis Bank: Your Credit Card XX4535 was used for INR 50.00 at TEST SHOP.","Credit card","4535","Purchase",5000);
    expectBank("SBI app notification format","SBI Card","SBI Card payment of Rs. 800.00 received for card ending 9012.","Credit card","9012","Card repayment",80000);
    expect("SBI instrument without last four","VM-SBICRD","INR 20.00 spent on SBI Card at TEST SHOP.","SBI Card","Credit card","","Purchase",2000,"");
    expect("Axis ambiguous instrument","AX-AXISBK","INR 20.00 spent at TEST SHOP.","Axis Bank","","","Debit",2000,"");
    reject("OTP is ignored","AX-AXISBK","OTP 123456 for INR 500 spent on Credit Card XX4535.");
    reject("Failed transaction is ignored","AX-AXISBK","Transaction failed. INR 50 debited from A/c XX1234.");
    reject("Declined transaction is ignored","SBICRD","INR 50 spent on SBI Card ending 9012 was declined.");
    reject("Unsuccessful transaction is ignored","AX-AXISBK","INR 50.00 transaction unsuccessful on A/c XX1234.");
    reject("Not-debited alert is ignored","AX-AXISBK","Transaction not debited. INR 50.00 from A/c XX1234.");
    reject("Unprocessed alert is ignored","AX-AXISBK","INR 50.00 spent on A/c XX1234, not processed.");
    reject("Unknown transaction wording is ignored","AX-AXISBK","INR 50.00 on your Axis account XX1234.");
    reject("Missing amount is ignored","AX-AXISBK","INR spent on Credit Card XX4535 at TEST SHOP.");
    reject("Zero amount is ignored","AX-AXISBK","INR 0.00 debited from A/c XX1234.");
    reject("Over-limit amount is ignored","AX-AXISBK","INR 1000000001 debited from A/c XX1234.");
    reject("Numeric SMS sender is ignored","+919999999999","INR 50 spent on Credit Card XX4535.");
    reject("Unsupported SMS bank is ignored","VM-ICICIB","INR 50 credited to Account XX1234.");
    rejectBank("Unsupported notification bank is ignored","Unknown Bank","INR 50 credited to Account XX1234.");
    reject("Statement without total is ignored","SBICRD","Statement for SBI Card ending 9012. Minimum Amount Due Rs. 100. Payment due date: 20/12/2026.");
    reject("Null SMS body is ignored","AX-AXISBK",null);

    long spend=0;
    for(Parser.Entry e:new Parser.Entry[]{
        Parser.parse("AX-AXISBK","INR 50.00 spent on Axis Bank Credit Card no. XX4535 at TEST SHOP."),
        Parser.parse("VM-AXISBK-T","INR 30.00 spent on Axis Bank Credit Card no. XX4535 at TEST SHOP."),
        Parser.parse("AX-AXISBK","INR 20.00 spent on Axis Bank Credit Card no. XX4535 at TEST SHOP.")}) {
      if(e==null)throw new AssertionError("synthetic spend-total case failed to parse");
      spend+=e.paise;
    }
    if(spend!=10000)throw new AssertionError("expected synthetic purchase total ₹100, got "+spend);
    cases++;
    if(cases!=43)throw new AssertionError("expected 43 cases, got "+cases);
    System.out.println(cases+" synthetic alert use cases passed, including incoming money and the ₹100 spending total");
  }
}
