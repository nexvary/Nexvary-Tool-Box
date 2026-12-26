import com.nexvary.share.Pair;
import java.io.*;
import java.nio.file.*;

class Interop {
    static Pair next(Path path)throws Exception{
        for(int i=0;i<600&&!Files.exists(path);i++)Thread.sleep(50);
        String code=Files.readString(path);
        Files.delete(path);
        return new Pair(code);
    }
    public static void main(String[] args)throws Exception{
        Path path=Path.of(args[0]);
        Pair receiver=next(path);
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();
        receiver.receive(buffer);
        byte[] data=buffer.toByteArray();
        receiver.verify(new ByteArrayInputStream(data));
        Files.createFile(Path.of(args[0]+".ok"));
        Pair sender=next(path);
        String digest=sender.copy(new ByteArrayInputStream(data),null,-1);
        sender.send(new ByteArrayInputStream(data),data.length,digest);
        Files.createFile(Path.of(args[0]+".ok"));
    }
}
