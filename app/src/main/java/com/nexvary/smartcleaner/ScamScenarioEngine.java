package com.nexvary.smartcleaner;
import java.util.*;
public final class ScamScenarioEngine{
 public static class Scenario{public final String title,signal,action;Scenario(String a,String b,String c){title=a;signal=b;action=c;}}
 public static List<Scenario> all(){return Arrays.asList(
 new Scenario("Fake bank employee","Caller asks for OTP/PIN or asks you to install an app","End the call. Use the official bank number yourself."),
 new Scenario("Remote support fraud","Someone asks for screen sharing, AnyDesk, TeamViewer or similar","Do not grant remote control while banking. Remove access and contact the bank."),
 new Scenario("Prize / refund trap","Message promises money but asks for card or verification data","Do not provide card data. Verify through the official service."),
 new Scenario("Account suspension scare","Urgent message says your account will be blocked unless you click a link","Do not use the link. Open the official app/site independently."),
 new Scenario("Merchant payment trick","Someone asks you to approve a request you do not understand","Reject it and independently verify the recipient and amount.")
 );}}
