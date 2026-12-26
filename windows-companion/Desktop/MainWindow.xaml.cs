using System.Windows;
using System.Windows.Media.Imaging;
using System.Windows.Threading;
using System.Net;
using System.Net.NetworkInformation;
using Microsoft.Win32;
using QRCoder;

namespace Nexvary.Share;

public partial class MainWindow : Window {
    Exchange? current;
    bool ar=System.Globalization.CultureInfo.CurrentUICulture.TwoLetterISOLanguageName=="ar";
    readonly DispatcherTimer timer=new(){Interval=TimeSpan.FromSeconds(1)};
    DateTime started;
    string T(string english,string arabic)=>ar?arabic:english;
    public MainWindow(){
        InitializeComponent();
        Address.ItemsSource=NetworkInterface.GetAllNetworkInterfaces()
            .Where(n=>n.OperationalStatus==OperationalStatus.Up)
            .SelectMany(n=>n.GetIPProperties().UnicastAddresses)
            .Select(a=>a.Address).Where(a=>Exchange.Local(a)&&!IPAddress.IsLoopback(a)).Distinct().ToList();
        Address.SelectedIndex=0;
        Labels();
        timer.Tick+=async (_,_)=>{
            if(current!=null && ((current.State=="waiting" && (DateTime.UtcNow-started).TotalMinutes>=5)
                  || (DateTime.UtcNow-started).TotalMinutes>=30)){
                await CloseSession();
                Report.Text=T("Session expired","انتهت الجلسة");
            }else Refresh();
        };
        Closed+=async (_,_)=>await CloseSession();
    }
    void Labels(){
        FlowDirection=ar?FlowDirection.RightToLeft:FlowDirection.LeftToRight;
        Network.Text=T("Private network address","عنوان الشبكة المحلية");
        Instructions.Text=T("Choose one file or a new destination. Show the private QR code to the other device in person. It grants one request for five minutes. Confirm the transfer here. Maximum 512 MiB.",
            "اختر ملفًا أو وجهة جديدة. اعرض الرمز الخاص مباشرة للجهاز الآخر. يسمح بطلب واحد خلال خمس دقائق. أكّد النقل هنا. الحد الأقصى ٥١٢ ميبيبايت.");
        Send.Content=T("Send file","إرسال ملف");
        Receive.Content=T("Receive file","استقبال ملف");
        Stop.Content=T("End session","إنهاء الجلسة");
        Refresh();
    }
    void ToggleLanguage(object sender,RoutedEventArgs e){ar=!ar;Labels();}
    async void Start(object sender,RoutedEventArgs args){
        if(Address.SelectedItem is not IPAddress ip)return;
        bool send=sender==Send;
        FileDialog picker=send?new OpenFileDialog():new SaveFileDialog{FileName="incoming.received",OverwritePrompt=true};
        if(picker.ShowDialog(this)!=true)return;
        await CloseSession();
        Send.IsEnabled=Receive.IsEnabled=Address.IsEnabled=Stop.IsEnabled=false;
        Report.Text=T("Preparing…","جارٍ التحضير…");
        try{
            current=await Exchange.Open(ip,picker.FileName,send,n=>Dispatcher.InvokeAsync(()=>
                MessageBox.Show(this,T($"Allow this one transfer of {n:N0} bytes?",$"السماح بهذه العملية بحجم {n:N0} بايت؟"),
                Title,MessageBoxButton.YesNo,MessageBoxImage.Question,MessageBoxResult.No)==MessageBoxResult.Yes).Task);
            using var generator=new QRCodeGenerator();
            using var matrix=generator.CreateQrCode(current.Pair,QRCodeGenerator.ECCLevel.M);
            using var png=new PngByteQRCode(matrix);
            using var bytes=new System.IO.MemoryStream(png.GetGraphic(6));
            var bitmap=new BitmapImage();
            bitmap.BeginInit();bitmap.CacheOption=BitmapCacheOption.OnLoad;bitmap.StreamSource=bytes;bitmap.EndInit();
            Code.Source=bitmap;
            started=DateTime.UtcNow;
            Stop.IsEnabled=true;
            timer.Start();
            Refresh();
        }catch{
            await CloseSession();
            Report.Text=T("Check the address, file size and permissions. Choose an unused destination.","تحقق من العنوان وحجم الملف والصلاحيات واختر اسمًا جديدًا.");
        }
    }
    void Refresh(){
        if(current==null){Report.Text=T("No session","لا توجد جلسة");return;}
        int seconds=Math.Max(0,300-(int)(DateTime.UtcNow-started).TotalSeconds);
        if(current.State!="waiting"||seconds==0)Code.Source=null;
        Report.Text=current.State switch {
            "waiting"=>seconds==0?T("Expired. End the session.","انتهت الصلاحية. أنهِ الجلسة."):T($"Private code · {seconds} s",$"رمز خاص · {seconds} ث"),
            "confirm"=>T("Awaiting approval","بانتظار الموافقة"),
            "moving"=>T("Transferred ","تم نقل ")+current.Bytes.ToString("N0")+T(" bytes"," بايت"),
            "received"=>T("Received and verified","تم الاستلام والتحقق"),
            "sent"=>T("Sent. Check receipt on the other device.","تم الإرسال. تحقق من الاستلام على الجهاز الآخر."),
            "declined"=>T("Declined","رُفض النقل"),
            "partial"=>T("Check destination for an incomplete file.","تحقق من الوجهة بحثًا عن ملف غير مكتمل."),
            _=>T("Transfer failed. Check both devices.","تعذّر النقل. افحص الجهازين.")
        };
    }
    async void Cancel(object sender,RoutedEventArgs args)=>await CloseSession();
    async Task CloseSession(){
        timer.Stop();
        Code.Source=null;
        var old=current;current=null;
        if(old!=null)await old.DisposeAsync();
        Send.IsEnabled=Receive.IsEnabled=Address.IsEnabled=true;
        Stop.IsEnabled=false;
        Refresh();
    }
}
