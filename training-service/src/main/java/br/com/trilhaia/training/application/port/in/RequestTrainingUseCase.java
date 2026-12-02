package br.com.trilhaia.training.application.port.in;

import br.com.trilhaia.training.domain.TrainingRequest;

/** Porta de entrada: solicitar o treinamento de um modelo (RNF02: sempre aceita). */
public interface RequestTrainingUseCase {

    TrainingRequest request(RequestTrainingCommand command);

    record RequestTrainingCommand(String modelName, String requestedBy) { }
}
