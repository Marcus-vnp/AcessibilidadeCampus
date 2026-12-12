package com.unir.maps;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

/**
 * Classe utilitária fornecida no material da disciplina. Permite redimensionar um
 * drawable (resourceId) para ser usado como ícone customizado de marcador no mapa.
 * Não é obrigatória para o funcionamento da atividade (usamos os marcadores padrão
 * coloridos por categoria com BitmapDescriptorFactory.defaultMarker), mas fica disponível
 * caso se queira usar imagens próprias para Rampa/Elevador/Obstáculo.
 */
public class Utils {

    public static BitmapDescriptor resizeIcon(Context context,
                                              int resourceId,
                                              int width,
                                              int height) {

        Bitmap bitmap = BitmapFactory.decodeResource(
                context.getResources(), resourceId
        );

        Bitmap resizedBitmap = Bitmap.createScaledBitmap(
                bitmap, width, height, true
        );

        return BitmapDescriptorFactory.fromBitmap(resizedBitmap);
    }
}
