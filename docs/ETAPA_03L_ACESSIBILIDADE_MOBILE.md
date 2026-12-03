# ElderConnect — Etapa 03L: acessibilidade da navegação Mobile

## Por que foi corrigido?
No Android com Expo SDK 54, a navegação do sistema pode aparecer sobre a área do aplicativo. O `App.js` usava `tabBarStyle` com `height:65` e `paddingBottom:7`, sem considerar `useSafeAreaInsets()`.

## Mudanças deste pacote
- `App.js`: calcula altura/padding da tab bar pela área segura do sistema e pelo tamanho de fonte; preserva todas as telas e rotas.
- `src/accessibility/tabBarLayout.js`: cálculo testável da barra inferior.
- `src/accessibility/tabBarLayout.test.js`: testes de inset Android, iPhone e fonte ampliada.
- Barra oculta automaticamente durante a digitação; rótulos e ícones um pouco maiores.

## Instalação
1. Confirmar `git status` e fazer backup das mudanças locais.
2. Copiar **somente** as pastas deste ZIP para a raiz do repositório ElderConnect; mesclar sem apagar pastas antigas.
3. No projeto: `npm --prefix .\frontend-mobile test` e `npm --prefix .\frontend-mobile run check`.
4. Reiniciar Expo: `cd frontend-mobile` e `npx expo start --clear`.

## Validação manual no Android
1. Abrir as abas Início, Explorar, Favoritos, Inscrições e Perfil.
2. Conferir que os ícones e os rótulos ficam **acima** dos botões de sistema Android e que todos recebem toque.
3. Em Configurações de Tela, aumentar o tamanho da fonte para ~130% e depois ~170%; repetir.
4. Testar teclado aberto na pesquisa e no Perfil: a barra deve sair da frente durante a digitação.
5. Conferir páginas de cadastro, detalhes, publicação e lista de participantes: não pode haver texto ou botão cortado.
6. Repetir com navegação por gestos, se disponível; conferir TalkBack se possível.

Este ajuste **não é uma certificação de acessibilidade**: requer teste no dispositivo e com pessoas do público-alvo.

## Observação
Não muda PostgreSQL, JWT, endpoint ou modelo ML. Não requer reinstalação de bibliotecas.
