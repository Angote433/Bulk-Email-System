package test;
import Messaging.*;
import service.EmailSevice;

import java.sql.Connection;
import java.util.List;

public class TestThreePhaseEmail {
    static void main() throws Exception{
        EmailSevice service = new EmailSevice("config.properties");
        service.executeThreePhase();
    }

}
