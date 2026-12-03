/**
 * Calcula a area da barra inferior para nao sobrepor os controles do Android/iOS.
 * Funcao pura para permitir testes sem emulador ou componentes React Native.
 * Expo SDK 54 usa edge-to-edge: a area dos botoes do sistema nao e espaco util.
 */
export function getTabBarLayout(bottomInset=0,fontScale=1,platform='android') {
  const inset=Number.isFinite(bottomInset)?Math.max(0,bottomInset):0;
  const scale=Number.isFinite(fontScale)?Math.min(2.5,Math.max(1,fontScale)):1;
  // Em algumas versoes do Expo Go o Android pode reportar inset zero.
  const minimumBottom=platform==='android'?24:8;
  const bottomSpace=Math.max(inset,minimumBottom);
  // Expande a barra se o usuario aumentar o tamanho da fonte do sistema.
  const contentHeight=70+Math.ceil((scale-1)*24);
  return {
    height:contentHeight+bottomSpace,
    paddingTop:8,
    paddingBottom:bottomSpace,
    borderTopColor:'#e5efe6',
    borderTopWidth:1,
    backgroundColor:'#fff'
  };
}
