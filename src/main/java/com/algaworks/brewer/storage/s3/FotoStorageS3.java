package com.algaworks.brewer.storage.s3;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.algaworks.brewer.storage.FotoStorage;

import net.coobird.thumbnailator.Thumbnails;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Profile("prod")
@Component
public class FotoStorageS3 implements FotoStorage {

	private static final Logger logger = LoggerFactory.getLogger(FotoStorageS3.class);

	private static final String BUCKET = "aw-brewer-fotos";

	private final S3Client s3Client;

	FotoStorageS3(S3Client s3Client) {
		this.s3Client = s3Client;
	}

	@Override
	public String salvar(MultipartFile[] files) {
		String novoNome = null;
		if (files != null && files.length > 0) {
			MultipartFile arquivo = files[0];
			novoNome = renomearArquivo(arquivo.getOriginalFilename());

			try {
				enviarFoto(novoNome, arquivo);
				enviarThumbnail(novoNome, arquivo);
			} catch (IOException e) {
				throw new RuntimeException("Erro salvando arquivo no S3", e);
			}
		}

		return novoNome;
	}

	@Override
	public byte[] recuperar(String foto) {
		GetObjectRequest request = GetObjectRequest.builder()
				.bucket(BUCKET)
				.key(foto)
				.build();

		try (ResponseInputStream<GetObjectResponse> is = s3Client.getObject(request)) {
			return is.readAllBytes();
		} catch (IOException e) {
			logger.error("Não conseguiu recuperar foto do S3", e);
			return new byte[0];
		}
	}

	@Override
	public byte[] recuperarThumbnail(String foto) {
		return recuperar(FotoStorage.THUMBNAIL_PREFIX + foto);
	}

	@Override
	public void excluir(String foto) {
		List<ObjectIdentifier> keys = List.of(
				ObjectIdentifier.builder().key(foto).build(),
				ObjectIdentifier.builder().key(FotoStorage.THUMBNAIL_PREFIX + foto).build());

		DeleteObjectsRequest request = DeleteObjectsRequest.builder()
				.bucket(BUCKET)
				.delete(Delete.builder().objects(keys).build())
				.build();

		s3Client.deleteObjects(request);
	}

	@Override
	public String getUrl(String foto) {
		if (StringUtils.hasText(foto)) {
			return "https://s3-us-west-2.amazonaws.com/aw-brewer-fotos/" + foto;
		}

		return null;
	}

	private void enviarFoto(String novoNome, MultipartFile arquivo) throws IOException {
		PutObjectRequest request = PutObjectRequest.builder()
				.bucket(BUCKET)
				.key(novoNome)
				.contentType(arquivo.getContentType())
				.build();

		s3Client.putObject(request, RequestBody.fromInputStream(arquivo.getInputStream(), arquivo.getSize()));
	}

	private void enviarThumbnail(String novoNome, MultipartFile arquivo) throws IOException {
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		Thumbnails.of(arquivo.getInputStream()).size(40, 68).toOutputStream(os);
		byte[] array = os.toByteArray();

		PutObjectRequest request = PutObjectRequest.builder()
				.bucket(BUCKET)
				.key(FotoStorage.THUMBNAIL_PREFIX + novoNome)
				.contentType(arquivo.getContentType())
				.build();

		s3Client.putObject(request, RequestBody.fromBytes(array));
	}

}