package tech.mrnothing.walletpreview;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.Locale;

final class ReadOnlyBalances {
 static final String[] BASE_ENDPOINTS={"https://mainnet.base.org","https://base-rpc.publicnode.com"};
 static final String UNAVAILABLE="Unavailable";
 interface Rpc {String request(String uri,String method,String params) throws Exception;}
 static String read(String[] endpoints,int expectedChain,String method,String params,Rpc rpc) throws IOException {
  if(!"eth_getBalance".equals(method)&&!"eth_call".equals(method)) throw new IOException("Read-only methods only");
  for(String url:endpoints)try {
   if(!BigInteger.valueOf(expectedChain).equals(hex(rpc.request(url,"eth_chainId","[]"))))continue;
   String value=rpc.request(url,method,params);
   hex(value);
   return value;
  }catch(Exception e){ /* try only the bounded listed alternatives */ }
  throw new IOException("Balance unavailable");
 }
 static BigInteger hex(String value) throws IOException {
  if(value==null||!value.matches("0x[0-9a-fA-F]{1,64}"))throw new IOException("Invalid balance");
  return new BigInteger(value.substring(2),16);
 }
 static String format(String value,int decimals,String symbol) throws IOException {
  BigDecimal n=new BigDecimal(hex(value),decimals);
  NumberFormat f=NumberFormat.getNumberInstance(Locale.US);f.setMaximumFractionDigits(6);
  return (n.signum()>0&&n.compareTo(new BigDecimal("0.000001"))<0?"<0.000001":f.format(n))+" "+symbol;
 }
}
