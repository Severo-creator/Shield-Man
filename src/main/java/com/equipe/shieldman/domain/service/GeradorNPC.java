package com.equipe.shieldman.domain.service;

import com.equipe.shieldman.domain.model.CatalogoNPC;
import com.equipe.shieldman.domain.model.NPCGerado;

public interface GeradorNPC {
    NPCGerado gerar(CatalogoNPC catalogo);
}
