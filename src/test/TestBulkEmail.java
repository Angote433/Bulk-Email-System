package test;

import Messaging.*;
import service.EmailSevice;

import java.sql.Connection;
import java.util.List;

public class TestBulkEmail {

     static void main() {
         try {
             EmailSevice service = new EmailSevice("config.properties");
             //service.execute();
             service.executeThreePhase();
         } catch (Exception e) {
             e.printStackTrace();
         }


     }
}

