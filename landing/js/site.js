// Contato da página de vendas. Preencha antes de publicar.
// whatsapp: só números, com DDI e DDD (ex.: '5531999998888'). email: usado se não houver WhatsApp.
const CONTATO = {
  whatsapp: '',
  email: ''
};

document.addEventListener('DOMContentLoaded', () => {
  // Cabeçalho ganha fundo ao rolar
  const topo = document.getElementById('topo');
  const ajustarTopo = () => {
    const rolou = window.scrollY > 24;
    topo.classList.toggle('bg-marinho/90', rolou);
    topo.classList.toggle('backdrop-blur-md', rolou);
    topo.classList.toggle('shadow-lg', rolou);
  };
  ajustarTopo();
  window.addEventListener('scroll', ajustarTopo, { passive: true });

  // Animação de entrada ao rolar
  const animados = document.querySelectorAll('.anima');
  if ('IntersectionObserver' in window) {
    const observador = new IntersectionObserver((entradas) => {
      entradas.forEach((e) => {
        if (e.isIntersecting) { e.target.classList.add('visivel'); observador.unobserve(e.target); }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
    animados.forEach((el) => observador.observe(el));
  } else {
    animados.forEach((el) => el.classList.add('visivel'));
  }

  document.getElementById('ano').textContent = new Date().getFullYear();

  // Botão flutuante só aparece com WhatsApp configurado
  const flutuante = document.getElementById('whatsapp-flutuante');
  if (CONTATO.whatsapp) {
    flutuante.href = `https://wa.me/${CONTATO.whatsapp}?text=${encodeURIComponent('Olá! Quero conhecer o SGT J.NET.')}`;
    flutuante.target = '_blank';
    flutuante.rel = 'noopener';
    flutuante.classList.replace('hidden', 'grid');
  }

  // Formulário: monta a mensagem e abre o WhatsApp (ou o e-mail)
  const form = document.getElementById('form-contato');
  const aviso = document.getElementById('form-aviso');
  if (!CONTATO.whatsapp && CONTATO.email) aviso.textContent = 'Seu programa de e-mail abrirá com a mensagem pronta.';

  form.addEventListener('submit', (ev) => {
    ev.preventDefault();
    const dados = Object.fromEntries(new FormData(form));
    const faltando = ['nome', 'provedor'].filter((c) => !dados[c] || !dados[c].trim());
    form.querySelectorAll('input').forEach((i) => i.classList.remove('border-red-500'));
    if (faltando.length) {
      faltando.forEach((c) => form.elements[c].classList.add('border-red-500'));
      form.elements[faltando[0]].focus();
      aviso.textContent = 'Preencha seu nome e o nome do provedor.';
      aviso.className = 'mt-3 text-center text-sm font-semibold text-red-600';
      return;
    }
    const texto = [
      'Olá! Quero agendar uma demonstração do SGT J.NET.',
      `Nome: ${dados.nome.trim()}`,
      `Provedor: ${dados.provedor.trim()}`,
      dados.cidade && dados.cidade.trim() ? `Cidade: ${dados.cidade.trim()}` : null,
      `Técnicos em campo: ${dados.tecnicos}`
    ].filter(Boolean).join('\n');

    if (CONTATO.whatsapp) {
      window.open(`https://wa.me/${CONTATO.whatsapp}?text=${encodeURIComponent(texto)}`, '_blank', 'noopener');
    } else if (CONTATO.email) {
      window.location.href = `mailto:${CONTATO.email}?subject=${encodeURIComponent('Demonstração do SGT J.NET')}&body=${encodeURIComponent(texto)}`;
    } else {
      aviso.textContent = 'Contato ainda não configurado. Edite CONTATO em js/site.js.';
      aviso.className = 'mt-3 text-center text-sm font-semibold text-amber-600';
      return;
    }
    aviso.textContent = 'Obrigado! Abrimos a conversa com a mensagem pronta.';
    aviso.className = 'mt-3 text-center text-sm font-semibold text-emerald-600';
  });
});
