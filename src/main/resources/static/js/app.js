// SGT J.NET — comportamento das telas.

// HTMX: envia o token CSRF do Spring Security em toda requisição.
document.addEventListener('htmx:configRequest', (e) => {
  const token = document.querySelector('meta[name="_csrf"]');
  const header = document.querySelector('meta[name="_csrf_header"]');
  if (token && header) e.detail.headers[header.content] = token.content;
});

// Linhas de tabela clicáveis.
document.addEventListener('click', (e) => {
  const linha = e.target.closest('tr[data-href]');
  if (linha && !e.target.closest('a, button, form')) window.location = linha.dataset.href;
});

// Fotos: reduz no próprio celular antes de enviar (economiza dados móveis).
// O servidor comprime de novo, então funciona mesmo se o navegador não reduzir.
async function reduzirImagem(arquivo, ladoMaximo = 1600, qualidade = 0.8) {
  if (!arquivo.type.startsWith('image/')) return arquivo;
  try {
    const bitmap = await createImageBitmap(arquivo);
    const escala = Math.min(1, ladoMaximo / Math.max(bitmap.width, bitmap.height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.round(bitmap.width * escala);
    canvas.height = Math.round(bitmap.height * escala);
    canvas.getContext('2d').drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    const blob = await new Promise((ok) => canvas.toBlob(ok, 'image/jpeg', qualidade));
    return blob && blob.size < arquivo.size ? new File([blob], 'foto.jpg', { type: 'image/jpeg' }) : arquivo;
  } catch {
    return arquivo;
  }
}

document.addEventListener('change', async (e) => {
  const input = e.target.closest('input[data-envio-foto]');
  if (!input || !input.files.length) return;
  const form = input.closest('form');
  const status = form.querySelector('[data-status]');
  const botao = form.querySelector('[data-botao-foto]');
  botao.disabled = true;
  status.textContent = 'Enviando foto…';
  const dados = new FormData(form);
  dados.set('arquivo', await reduzirImagem(input.files[0]));
  const resposta = await fetch(form.action, { method: 'POST', body: dados, headers: { 'HX-Request': 'true' } });
  const recarregar = resposta.headers.get('HX-Redirect');
  if (recarregar) {
    window.location = recarregar; // erro: a página mostra a mensagem
    return;
  }
  if (resposta.ok) {
    const destino = document.querySelector(form.dataset.alvo);
    destino.outerHTML = await resposta.text();
    status.textContent = 'Foto enviada.';
    htmx.process(document.body);
    document.body.dispatchEvent(new Event('foto-enviada'));
  } else {
    status.textContent = 'Não foi possível enviar a foto. Tente de novo.';
  }
  input.value = '';
  botao.disabled = false;
});
